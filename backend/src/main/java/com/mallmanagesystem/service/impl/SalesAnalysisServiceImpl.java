package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.SalesReportQueryDTO;
import com.mallmanagesystem.entity.ReportExportLog;
import com.mallmanagesystem.entity.SysUserPreference;
import com.mallmanagesystem.mapper.ReportExportLogMapper;
import com.mallmanagesystem.mapper.SalesAnalysisMapper;
import com.mallmanagesystem.mapper.SysUserPreferenceMapper;
import com.mallmanagesystem.service.ISalesAnalysisService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesAnalysisServiceImpl implements ISalesAnalysisService {

    private final SalesAnalysisMapper salesAnalysisMapper;
    private final SysUserPreferenceMapper preferenceMapper;
    private final ReportExportLogMapper exportLogMapper;

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public Result<PageResult<SalesDailyReportVO>> r1Daily(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesDailyReportVO> list = salesAnalysisMapper.selectR1Daily(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesDailyReportVO>> r2Monthly(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesDailyReportVO> list = salesAnalysisMapper.selectR2Monthly(params);

        for (SalesDailyReportVO vo : list) {
            fillYoyMom(vo, params);
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<Map<String, Object>>> r3Detail(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<Map<String, Object>> list = salesAnalysisMapper.selectR3Detail(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesRankingVO>> r4Ranking(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        if (dto.getTopN() == null || dto.getTopN() <= 0) {
            dto.setTopN(20);
        }
        if (dto.getSortDir() == null) {
            dto.setSortDir("DESC");
        }
        params.put("dimensionType", dto.getDimensions() != null ? dto.getDimensions() : "partner");
        params.put("sortBy", dto.getSortBy() != null ? dto.getSortBy() : "sales");
        params.put("sortDir", dto.getSortDir());
        params.put("topN", dto.getTopN());

        List<SalesRankingVO> list = salesAnalysisMapper.selectR4Ranking(params);

        BigDecimal totalSales = salesAnalysisMapper.selectR4TotalSales(params);
        int rank = 1;
        for (SalesRankingVO vo : list) {
            vo.setRank(rank++);
            if (totalSales != null && totalSales.compareTo(BigDecimal.ZERO) > 0 && vo.getSalesAmount() != null) {
                vo.setContribution(vo.getSalesAmount().divide(totalSales, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesStructureVO>> r5Structure(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesStructureVO> list = salesAnalysisMapper.selectR5Structure(params);

        BigDecimal total = BigDecimal.ZERO;
        for (SalesStructureVO vo : list) {
            if (vo.getSalesAmount() != null) {
                total = total.add(vo.getSalesAmount());
            }
        }
        for (SalesStructureVO vo : list) {
            if (total.compareTo(BigDecimal.ZERO) > 0 && vo.getSalesAmount() != null) {
                vo.setSalesProportion(vo.getSalesAmount().divide(total, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesCustomerVO>> r6Customer(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesCustomerVO> list = salesAnalysisMapper.selectR6Customer(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesReturnVO>> r7Return(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesReturnVO> list = salesAnalysisMapper.selectR7Return(params);
        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<PageResult<SalesTrendVO>> r8Trend(SalesReportQueryDTO dto) {
        Map<String, Object> params = buildParams(dto);
        List<SalesTrendVO> list = salesAnalysisMapper.selectR8Trend(params);

        if (!list.isEmpty() && dto.getStartDate() != null && dto.getEndDate() != null) {
            LocalDate start = LocalDate.parse(dto.getStartDate(), DF);
            LocalDate end = LocalDate.parse(dto.getEndDate(), DF);

            Map<String, Object> prevParams = buildParams(dto);
            prevParams.put("startDate", start.minusYears(1).format(DF));
            prevParams.put("endDate", end.minusYears(1).format(DF));
            List<SalesTrendVO> prevList = salesAnalysisMapper.selectR8Trend(prevParams);

            BigDecimal prevTotal = BigDecimal.ZERO;
            for (SalesTrendVO pv : prevList) {
                prevTotal = prevTotal.add(pv.getNetSalesAmount() != null ? pv.getNetSalesAmount() : BigDecimal.ZERO);
            }
            BigDecimal currTotal = BigDecimal.ZERO;
            for (SalesTrendVO cv : list) {
                currTotal = currTotal.add(cv.getNetSalesAmount() != null ? cv.getNetSalesAmount() : BigDecimal.ZERO);
            }

            if (prevTotal.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal yoyRate = currTotal.subtract(prevTotal).divide(prevTotal, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
                for (SalesTrendVO vo : list) {
                    vo.setYoyRate(yoyRate);
                    vo.setPrevSalesAmount(prevTotal);
                }
            }

            // YTD
            Map<String, Object> ytdParams = buildParams(dto);
            ytdParams.put("startDate", start.withDayOfYear(1).format(DF));
            ytdParams.put("endDate", dto.getEndDate());
            List<SalesTrendVO> ytdList = salesAnalysisMapper.selectR8Trend(ytdParams);
            BigDecimal ytdTotal = BigDecimal.ZERO;
            for (SalesTrendVO yv : ytdList) {
                ytdTotal = ytdTotal.add(yv.getNetSalesAmount() != null ? yv.getNetSalesAmount() : BigDecimal.ZERO);
            }
            for (SalesTrendVO vo : list) {
                vo.setYtdAmount(ytdTotal);
            }
        }

        return Result.success(paginate(list, dto.getPageNum(), dto.getPageSize()));
    }

    @Override
    public Result<String> getTaxMode() {
        String taxMode = resolveTaxMode(null);
        return Result.success("操作成功", taxMode);
    }

    @Override
    public Result<Void> setTaxMode(String taxMode) {
        Long userId = SecurityUtils.getCurrentUserId();
        LambdaQueryWrapper<SysUserPreference> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserPreference::getUserId, userId)
                .eq(SysUserPreference::getPrefKey, "REPORT_TAX_MODE");
        SysUserPreference pref = preferenceMapper.selectOne(wrapper);

        if (pref == null) {
            pref = new SysUserPreference();
            pref.setUserId(userId);
            pref.setPrefKey("REPORT_TAX_MODE");
            pref.setPrefValue(taxMode);
            pref.setCreateBy(SecurityUtils.getCurrentUsername());
            preferenceMapper.insert(pref);
        } else {
            pref.setPrefValue(taxMode);
            pref.setUpdateBy(SecurityUtils.getCurrentUsername());
            preferenceMapper.updateById(pref);
        }

        return Result.success();
    }

    // ========== helpers ==========

    private Map<String, Object> buildParams(SalesReportQueryDTO dto) {
        Map<String, Object> params = new HashMap<>();
        String startDate = dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now().minusMonths(1).format(DF);
        String endDate = dto.getEndDate() != null ? dto.getEndDate() : LocalDate.now().format(DF);
        params.put("startDate", startDate);
        params.put("endDate", endDate);
        params.put("businessMode", dto.getBusinessMode());
        params.put("taxMode", resolveTaxMode(dto.getTaxMode()));
        params.put("orgId", dto.getOrgId());
        params.put("storeId", dto.getStoreId());
        params.put("deptId", dto.getDeptId());
        params.put("floorId", dto.getFloorId());
        params.put("shopId", dto.getShopId());
        params.put("partnerId", dto.getPartnerId());
        params.put("brandId", dto.getBrandId());
        params.put("categoryId", dto.getCategoryId());
        params.put("dimensions", dto.getDimensions());
        return params;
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

    private void fillYoyMom(SalesDailyReportVO vo, Map<String, Object> params) {
        try {
            String period = vo.getPeriod();
            if (period == null || period.length() < 7) return;

            int year = Integer.parseInt(period.substring(0, 4));
            int month = Integer.parseInt(period.substring(5, 7));
            LocalDate monthStart = LocalDate.of(year, month, 1);
            LocalDate monthEnd = monthStart.with(TemporalAdjusters.lastDayOfMonth());

            // 同比：去年同期
            Map<String, Object> yoyParams = new HashMap<>(params);
            yoyParams.put("startDate", monthStart.minusYears(1).format(DF));
            yoyParams.put("endDate", monthEnd.minusYears(1).format(DF));
            BigDecimal yoyAmount = salesAnalysisMapper.selectR2YoyAmount(yoyParams);
            vo.setYoyAmount(yoyAmount);
            if (yoyAmount != null && yoyAmount.compareTo(BigDecimal.ZERO) > 0 && vo.getNetSalesAmount() != null) {
                vo.setYoyRate(vo.getNetSalesAmount().subtract(yoyAmount).divide(yoyAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }

            // 环比：上月
            Map<String, Object> momParams = new HashMap<>(params);
            LocalDate prevMonthStart = monthStart.minusMonths(1);
            LocalDate prevMonthEnd = prevMonthStart.with(TemporalAdjusters.lastDayOfMonth());
            momParams.put("startDate", prevMonthStart.format(DF));
            momParams.put("endDate", prevMonthEnd.format(DF));
            BigDecimal momAmount = salesAnalysisMapper.selectR2MomAmount(momParams);
            vo.setMomAmount(momAmount);
            if (momAmount != null && momAmount.compareTo(BigDecimal.ZERO) > 0 && vo.getNetSalesAmount() != null) {
                vo.setMomRate(vo.getNetSalesAmount().subtract(momAmount).divide(momAmount, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100")));
            }
        } catch (Exception e) {
            log.debug("Failed to fill YoY/MoM for period={}", vo.getPeriod());
        }
    }

    private <T> PageResult<T> paginate(List<T> list, int pageNum, int pageSize) {
        int total = list.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<T> pageData = start < total ? list.subList(start, end) : new ArrayList<T>();
        return new PageResult<>(pageData, (long) total, (long) pageSize, (long) pageNum);
    }

    protected void logExport(String reportId, String filterJson, int rowCount) {
        try {
            ReportExportLog exportLog = new ReportExportLog();
            exportLog.setReportId(reportId);
            exportLog.setFilterJson(filterJson);
            exportLog.setExportFormat("XLSX");
            exportLog.setRowCount(rowCount);
            exportLog.setExportedBy(SecurityUtils.getCurrentUsername());
            exportLogMapper.insert(exportLog);
        } catch (Exception e) {
            log.warn("导出审计日志写入失败：{}", e.getMessage());
        }
    }
}
