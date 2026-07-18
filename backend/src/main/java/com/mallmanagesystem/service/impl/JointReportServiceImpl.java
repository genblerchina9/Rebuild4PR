package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.JointReportQueryDTO;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.mapper.JointContractMapper;
import com.mallmanagesystem.mapper.JointReportMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.IJointReportService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class JointReportServiceImpl implements IJointReportService {

    private final JointReportMapper jointReportMapper;
    private final JointContractMapper jointContractMapper;
    private final SysUserPreferenceMapper preferenceMapper;

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public Result<PageResult<SalesCommissionVO>> r9Commission(JointReportQueryDTO dto) {
        Map<String, Object> params = buildR9Params(dto);
        List<SalesCommissionVO> list = jointReportMapper.selectR9Commission(params);
        return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<GuaranteeTrackingVO>> r10Guarantee(JointReportQueryDTO dto) {
        Map<String, Object> params = buildR10Params(dto);
        List<GuaranteeTrackingVO> list = jointReportMapper.selectR10Guarantee(params);

        calculateConsecutiveMisses(list);

        return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SettlementProgressVO>> r11Settlement(JointReportQueryDTO dto) {
        Map<String, Object> params = buildR11Params(dto);
        List<SettlementProgressVO> list = jointReportMapper.selectR11Settlement(params);

        for (SettlementProgressVO vo : list) {
            vo.setProgressStatus(resolveProgressStatus(vo));
            vo.setLightStatus(resolveLightStatus(vo));
        }

        return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result r12Dashboard(JointReportQueryDTO dto) {
        // 列表模式：不传 partnerId 时返回商户汇总列表
        if (dto.getPartnerId() == null) {
            Map<String, Object> params = buildR12ListParams(dto);
            List<Map<String, Object>> list = jointReportMapper.selectR12MerchantList(params);
            return Result.success("操作成功", paginate(list, dto.getPageNum(), dto.getPageSize()));
        }

        // 详情模式：传 partnerId 时返回单个商户完整驾驶舱
        return r12DashboardDetail(dto);
    }

    private Result<PartnerDashboardVO> r12DashboardDetail(JointReportQueryDTO dto) {

        PartnerDashboardVO dashboard = new PartnerDashboardVO();
        dashboard.setPartnerId(dto.getPartnerId());

        fillContractInfo(dashboard, dto.getPartnerId());

        Map<String, Object> salesParams = buildR12Params(dto);

        Map<String, Object> currentSales = jointReportMapper.selectR12CurrentMonthSales(salesParams);
        if (currentSales != null) {
            dashboard.setCurrentMonthSales(toBigDecimal(currentSales.get("currentMonthSales")));
            dashboard.setCurrentMonthCommission(toBigDecimal(currentSales.get("currentMonthCommission")));
            dashboard.setCurrentMonthReturn(toBigDecimal(currentSales.get("currentMonthReturn")));
            dashboard.setCurrentMonthOrders(toInteger(currentSales.get("currentMonthOrders")));
        }

        Map<String, Object> ytdData = jointReportMapper.selectR12YtdSales(salesParams);
        if (ytdData != null) {
            dashboard.setYtdSales(toBigDecimal(ytdData.get("ytdSales")));
            dashboard.setYtdCommission(toBigDecimal(ytdData.get("ytdCommission")));
            dashboard.setYtdGrossProfit(toBigDecimal(ytdData.get("ytdGrossProfit")));
        }

        Map<String, Object> latestSettlement = jointReportMapper.selectR12LatestSettlement(salesParams);
        if (latestSettlement != null) {
            dashboard.setLatestSettlementMonth(toStringVal(latestSettlement.get("latestSettlementMonth")));
            dashboard.setLatestSettlementStatus(toStringVal(latestSettlement.get("latestSettlementStatus")));
            dashboard.setLatestPayableAmount(toBigDecimal(latestSettlement.get("latestPayableAmount")));
        }

        Map<String, Object> guarantee = jointReportMapper.selectR12CurrentGuarantee(salesParams);
        if (guarantee != null) {
            dashboard.setGuaranteeMet(toBoolean(guarantee.get("guaranteeMet")));
            dashboard.setGuaranteedSales(toBigDecimal(guarantee.get("guaranteedSales")));
            dashboard.setActualSales(toBigDecimal(guarantee.get("actualSales")));
            dashboard.setShortfall(toBigDecimal(guarantee.get("shortfall")));
        }

        List<Map<String, Object>> trendData = jointReportMapper.selectR12SalesTrend(salesParams);
        List<PartnerDashboardVO.MonthlyTrend> trendList = new ArrayList<PartnerDashboardVO.MonthlyTrend>();
        for (Map<String, Object> t : trendData) {
            PartnerDashboardVO.MonthlyTrend mt = new PartnerDashboardVO.MonthlyTrend();
            mt.setMonth(toStringVal(t.get("month")));
            mt.setSalesAmount(toBigDecimal(t.get("salesAmount")));
            mt.setCommissionAmount(toBigDecimal(t.get("commissionAmount")));
            trendList.add(mt);
        }
        dashboard.setSalesTrend(trendList);

        return Result.success("操作成功", dashboard);
    }

    // ========== helpers ==========

    private Map<String, Object> buildR9Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startDate = dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now().minusMonths(1).format(DF);
        String endDate = dto.getEndDate() != null ? dto.getEndDate() : LocalDate.now().format(DF);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("orgId", dto.getOrgId());
        params.put("storeId", dto.getStoreId());
        params.put("deptId", dto.getDeptId());
        params.put("floorId", dto.getFloorId());
        params.put("shopId", dto.getShopId());
        params.put("partnerId", dto.getPartnerId());
        params.put("brandId", dto.getBrandId());
        return params;
    }

    private Map<String, Object> buildR10Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startMonth = dto.getStartMonth() != null ? dto.getStartMonth() : LocalDate.now().minusMonths(6).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String endMonth = dto.getEndMonth() != null ? dto.getEndMonth() : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        params.put("startMonth", startMonth);
        params.put("endMonth", endMonth);
        params.put("startMonthCompact", startMonth.replace("-", ""));
        params.put("endMonthCompact", endMonth.replace("-", ""));
        params.put("partnerId", dto.getPartnerId());
        params.put("contractId", dto.getContractId());
        return params;
    }

    private Map<String, Object> buildR11Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startMonth = dto.getStartMonth() != null ? dto.getStartMonth() : LocalDate.now().minusMonths(3).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String endMonth = dto.getEndMonth() != null ? dto.getEndMonth() : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        params.put("startMonth", startMonth);
        params.put("endMonth", endMonth);
        params.put("orgId", dto.getOrgId());
        params.put("deptId", dto.getDeptId());
        params.put("partnerId", dto.getPartnerId());
        params.put("contractId", dto.getContractId());
        return params;
    }

    private Map<String, Object> buildR12ListParams(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startDate = dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now().minusMonths(1).withDayOfMonth(1).format(DF);
        String endDate = dto.getEndDate() != null ? dto.getEndDate() : LocalDate.now().format(DF);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("orgId", dto.getOrgId());
        params.put("storeId", dto.getStoreId());
        params.put("deptId", dto.getDeptId());
        return params;
    }

    private Map<String, Object> buildR12Params(JointReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        LocalDate today = LocalDate.now();
        String monthStart = today.withDayOfMonth(1).format(DF);
        String monthEnd = today.format(DF);
        String ytdStart = today.withDayOfYear(1).format(DF);
        String trendStart = today.minusMonths(6).withDayOfMonth(1).format(DF);

        params.put("partnerId", dto.getPartnerId());
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("monthStart", monthStart);
        params.put("monthEnd", monthEnd);
        params.put("ytdStart", ytdStart);
        params.put("ytdEnd", monthEnd);
        params.put("trendStart", trendStart);
        params.put("trendEnd", monthEnd);
        params.put("currentMonthCompact", today.format(DateTimeFormatter.ofPattern("yyyyMM")));
        return params;
    }

    private void fillContractInfo(PartnerDashboardVO dashboard, Long partnerId) {
        try {
            LambdaQueryWrapper<JointContract> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(JointContract::getMerchantId, partnerId)
                    .in(JointContract::getStatus, "EFFECTIVE", "PENDING")
                    .orderByDesc(JointContract::getCreateTime)
                    .last("LIMIT 1");
            JointContract contract = jointContractMapper.selectOne(wrapper);
            if (contract != null) {
                dashboard.setMerchantName(contract.getMerchantName());
                dashboard.setBrandName(contract.getMainBrand());
                dashboard.setContractNo(contract.getContractNo());
                dashboard.setSettlementMode(contract.getSettlementMode());
                dashboard.setDefaultCommissionRate(contract.getDefaultCommissionRate());
                dashboard.setContractStart(contract.getStartDate() != null ? contract.getStartDate().format(DF) : null);
                dashboard.setContractEnd(contract.getEndDate() != null ? contract.getEndDate().format(DF) : null);
            }
        } catch (Exception e) {
            log.debug("Failed to load contract info for partnerId={}", partnerId);
        }
    }

    private void calculateConsecutiveMisses(List<GuaranteeTrackingVO> list) {
        Map<Long, List<GuaranteeTrackingVO>> byContract = new LinkedHashMap<>();
        for (GuaranteeTrackingVO vo : list) {
            Long cid = vo.getContractId();
            if (cid == null) continue;
            if (!byContract.containsKey(cid)) {
                byContract.put(cid, new ArrayList<GuaranteeTrackingVO>());
            }
            byContract.get(cid).add(vo);
        }

        for (Map.Entry<Long, List<GuaranteeTrackingVO>> entry : byContract.entrySet()) {
            List<GuaranteeTrackingVO> items = entry.getValue();
            // list is DESC by yearMonth, reverse for chronological order
            Collections.reverse(items);

            int consecutive = 0;
            for (GuaranteeTrackingVO vo : items) {
                if (Boolean.TRUE.equals(vo.getGuaranteeMet())) {
                    consecutive = 0;
                } else {
                    consecutive++;
                }
                vo.setConsecutiveMisses(consecutive);
            }
        }
    }

    private String resolveProgressStatus(SettlementProgressVO vo) {
        String ss = vo.getSettlementStatus();
        String as = vo.getApprovalStatus();
        String bs = vo.getBillStatus();

        if ("DRAFT".equals(ss)) return "待结算";
        if ("CONFIRMED".equals(ss)) {
            if (as == null || "PENDING".equals(as)) return "待审批";
            if ("APPROVING".equals(as)) return "审批中";
            if ("REJECTED".equals(as)) return "审批驳回";
            if ("APPROVED".equals(as)) {
                if (bs == null) return "待生成账单";
                if ("DRAFT".equals(bs)) return "待确认账单";
                if ("CONFIRMED".equals(bs)) return "待付款";
                if ("PARTIAL".equals(bs)) return "部分付款";
                if ("PAID".equals(bs)) return "已付款";
                if ("OVERDUE".equals(bs)) return "逾期";
            }
        }
        if ("SETTLED".equals(ss)) return "已结算";
        if ("PAID".equals(ss)) return "已付款";
        if ("OVERDUE".equals(bs)) return "逾期";
        return "未知";
    }

    private String resolveLightStatus(SettlementProgressVO vo) {
        String bs = vo.getBillStatus();
        String ss = vo.getSettlementStatus();

        if ("OVERDUE".equals(bs)) return "RED";
        if ("PAID".equals(bs) || "PAID".equals(ss)) return "GREEN";
        if ("DRAFT".equals(ss) && vo.getSettlementMonth() != null) {
            try {
                LocalDate settleMonth = LocalDate.parse(vo.getSettlementMonth() + "-01", DF);
                long daysSince = java.time.temporal.ChronoUnit.DAYS.between(settleMonth.plusMonths(1), LocalDate.now());
                if (daysSince > 10) return "YELLOW";
            } catch (Exception ignored) {}
        }
        return "NORMAL";
    }

    private String resolveTaxMode(String requested) {
        if (requested != null && !requested.isEmpty()) {
            return requested;
        }
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            LambdaQueryWrapper<SysUserPreference> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserPreference::getUserId, userId)
                    .eq(SysUserPreference::getPrefKey, "REPORT_TAX_MODE");
            SysUserPreference pref = preferenceMapper.selectOne(wrapper);
            if (pref != null && pref.getPrefValue() != null) {
                return pref.getPrefValue();
            }
        } catch (Exception e) {
            log.debug("Failed to read tax mode preference, using default GROSS");
        }
        return "GROSS";
    }

    private <T> PageResult<T> paginate(List<T> list, int pageNum, int pageSize) {
        int total = list.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<T> pageData = start < total ? list.subList(start, end) : new ArrayList<T>();
        return new PageResult<>(pageData, (long) total, (long) pageSize, (long) pageNum);
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        try {
            return new BigDecimal(val.toString());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private Integer toInteger(Object val) {
        if (val == null) return 0;
        if (val instanceof Integer) return (Integer) val;
        if (val instanceof Long) return ((Long) val).intValue();
        try {
            return Integer.parseInt(val.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    private Boolean toBoolean(Object val) {
        if (val == null) return null;
        if (val instanceof Boolean) return (Boolean) val;
        if (val instanceof Integer) return ((Integer) val) != 0;
        if (val instanceof Long) return ((Long) val) != 0;
        return Boolean.parseBoolean(val.toString());
    }

    private String toStringVal(Object val) {
        return val != null ? val.toString() : null;
    }
}
