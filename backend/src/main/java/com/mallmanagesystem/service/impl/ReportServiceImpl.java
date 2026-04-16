package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.service.IReportService;
import com.mallmanagesystem.vo.report.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 报表服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements IReportService {

    private final ReportMapper reportMapper;

    @Override
    public Map<String, Object> getShopLedger(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        // 明细列表
        List<ShopLedgerVO> list = reportMapper.selectShopLedger(params);
        result.put("list", list);
        // 汇总统计
        Map<String, Object> summary = reportMapper.selectShopLedgerSummary(params);
        result.put("summary", summary != null ? summary : new HashMap<>());
        return result;
    }

    @Override
    public Map<String, Object> getLeaseRateAnalysis(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("byFloor", reportMapper.selectLeaseRateByFloor(params));
        result.put("byBusinessType", reportMapper.selectLeaseRateByBusinessType(params));
        return result;
    }

    @Override
    public List<Map<String, Object>> getVacantShops(Map<String, Object> params) {
        return reportMapper.selectVacantShops(params);
    }

    @Override
    public Map<String, Object> getContractExpiry(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("list", reportMapper.selectContractExpiry(params));
        result.put("buckets", reportMapper.selectContractExpiryBuckets());
        return result;
    }

    @Override
    public LeasingProgressVO getLeasingProgress(Map<String, Object> params) {
        LeasingProgressVO vo = new LeasingProgressVO();

        // 进度分布
        List<LeasingProgressVO.StatusCount> distribution = reportMapper.selectGlobalProgressDistribution(params);
        vo.setProgressDistribution(distribution);

        // 计算KPI
        int total = 0;
        int signed = 0; // SIGNED + ENTERED + RENOVATING
        int entered = 0; // ENTERED
        for (LeasingProgressVO.StatusCount sc : distribution) {
            total += sc.getCount();
            if ("SIGNED".equals(sc.getStatus()) || "ENTERED".equals(sc.getStatus()) || "RENOVATING".equals(sc.getStatus())) {
                signed += sc.getCount();
            }
            if ("ENTERED".equals(sc.getStatus())) {
                entered += sc.getCount();
            }
        }
        vo.setTotalShops(total);

        // 签约率和开业率用面积计算更准确，但此处先用铺位数近似
        vo.setSignRate(total > 0
                ? BigDecimal.valueOf(signed).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        vo.setOpenRate(total > 0
                ? BigDecimal.valueOf(entered).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 各楼层签约率
        vo.setFloorSignRates(reportMapper.selectFloorSignRates(params));

        // 各业态签约情况
        vo.setBusinessTypeSigns(reportMapper.selectBusinessTypeSignStats(params));

        // 增强指标
        vo.setRemainingRentableArea(reportMapper.selectRemainingRentableArea(params));
        vo.setVacantShopCount(reportMapper.selectVacantShopCount(params));
        vo.setAvgSigningCycleDays(reportMapper.selectAvgSigningCycle());

        return vo;
    }

    @Override
    public RevenueMonthlyVO getRevenueMonthly(String startMonth, String endMonth, Long buildingId) {
        // 默认最近12个月
        if (startMonth == null || endMonth == null) {
            LocalDate now = LocalDate.now();
            endMonth = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            startMonth = now.minusMonths(11).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        RevenueMonthlyVO vo = new RevenueMonthlyVO();

        // 月度趋势
        List<RevenueMonthlyVO.MonthlyTrend> trends = reportMapper.selectMonthlyRevenueTrend(startMonth, endMonth, buildingId);
        vo.setMonthlyTrends(trends);

        // 当月汇总 — 取趋势数据中实际最新的月份
        String latestMonth = endMonth;
        if (!trends.isEmpty()) {
            RevenueMonthlyVO.MonthlyTrend latest = trends.get(trends.size() - 1);
            latestMonth = latest.getYearMonth();
            vo.setTotalReceivable(latest.getReceivable());
            vo.setTotalReceived(latest.getReceived());
            BigDecimal outstanding = latest.getReceivable().subtract(latest.getReceived());
            vo.setOutstanding(outstanding.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : outstanding);
            vo.setCollectionRate(latest.getReceivable().compareTo(BigDecimal.ZERO) > 0
                    ? latest.getReceived().multiply(BigDecimal.valueOf(100)).divide(latest.getReceivable(), 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
        }

        // 费用项构成（最新有数据月份）
        vo.setFeeItemBreakdowns(reportMapper.selectFeeItemBreakdown(latestMonth, buildingId));

        // 各楼层收入（最新有数据月份）
        vo.setFloorRevenues(reportMapper.selectFloorRevenue(latestMonth, buildingId));

        return vo;
    }

    @Override
    public CollectionAlertVO getCollectionAlert(Map<String, Object> params) {
        CollectionAlertVO vo = new CollectionAlertVO();

        // 汇总统计
        Map<String, Object> summary = reportMapper.selectCollectionSummary(params);
        if (summary != null) {
            vo.setTotalReceivable(toBigDecimal(summary.get("totalReceivable")));
            vo.setTotalReceived(toBigDecimal(summary.get("totalReceived")));
            vo.setOverdueAmount(toBigDecimal(summary.get("overdueAmount")));
            vo.setOverdueCount(toInteger(summary.get("overdueCount")));
            vo.setAvgOverdueDays(toBigDecimal(summary.get("avgOverdueDays")));
        }

        // 逾期天数分布
        vo.setOverdueBuckets(reportMapper.selectOverdueBuckets(params));

        return vo;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        return new BigDecimal(val.toString());
    }

    private Integer toInteger(Object val) {
        if (val == null) return 0;
        if (val instanceof Integer) return (Integer) val;
        return Integer.parseInt(val.toString());
    }

    @Override
    public SalesEfficiencyVO getSalesEfficiency(String startMonth, String endMonth) {
        // 默认最近6个月
        if (startMonth == null || endMonth == null) {
            LocalDate now = LocalDate.now();
            endMonth = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            startMonth = now.minusMonths(5).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        SalesEfficiencyVO vo = new SalesEfficiencyVO();

        // 汇总
        Map<String, Object> summary = reportMapper.selectSalesSummary(startMonth, endMonth);
        BigDecimal totalSales = toBigDecimal(summary.get("totalSales"));
        BigDecimal totalRentedArea = toBigDecimal(summary.get("totalRentedArea"));
        vo.setTotalSales(totalSales);
        vo.setTotalRentedArea(totalRentedArea);
        vo.setOverallEfficiency(totalRentedArea.compareTo(BigDecimal.ZERO) > 0
                ? totalSales.divide(totalRentedArea, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 业态销售额
        List<SalesEfficiencyVO.BusinessTypeSales> salesByBiz = reportMapper.selectSalesByBusinessType(startMonth, endMonth);
        for (SalesEfficiencyVO.BusinessTypeSales biz : salesByBiz) {
            biz.setSalesRatio(totalSales.compareTo(BigDecimal.ZERO) > 0
                    ? biz.getSalesAmount().multiply(BigDecimal.valueOf(100)).divide(totalSales, 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
        }
        vo.setSalesByBusinessType(salesByBiz);

        // 坪效TOP10和末10
        vo.setTopShops(reportMapper.selectShopEfficiencyRank(startMonth, endMonth, "DESC", 10));
        vo.setBottomShops(reportMapper.selectShopEfficiencyRank(startMonth, endMonth, "ASC", 10));

        // 月度趋势
        vo.setMonthlyTrend(reportMapper.selectMonthlySalesTrend(startMonth, endMonth));

        // 环比增长：最近两个月对比
        List<SalesEfficiencyVO.MonthlySalesTrend> trends = vo.getMonthlyTrend();
        if (trends != null && trends.size() >= 2) {
            SalesEfficiencyVO.MonthlySalesTrend latest = trends.get(trends.size() - 1);
            SalesEfficiencyVO.MonthlySalesTrend prev = trends.get(trends.size() - 2);
            if (prev.getTotalSales().compareTo(BigDecimal.ZERO) > 0) {
                vo.setMomGrowth(latest.getTotalSales().subtract(prev.getTotalSales())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(prev.getTotalSales(), 1, RoundingMode.HALF_UP));
            }
        }

        return vo;
    }

    @Override
    public MerchantAnomalyVO getMerchantAnomaly(String currentMonth) {
        if (currentMonth == null) {
            currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        // 上月
        String previousMonth = LocalDate.parse(currentMonth + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                .minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));

        MerchantAnomalyVO vo = new MerchantAnomalyVO();

        // 健康度分布
        vo.setHealthDistribution(reportMapper.selectHealthDistribution(currentMonth));

        // 销售下滑≥20%的租户
        vo.setDecliningMerchants(reportMapper.selectDecliningMerchants(currentMonth, previousMonth, new BigDecimal("20")));

        // 坪效低于500元/㎡/月的租户
        vo.setLowEfficiencyWarnings(reportMapper.selectLowEfficiencyMerchants(currentMonth, new BigDecimal("500")));

        return vo;
    }

    @Override
    public Map<String, Object> getDashboardKPI(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        LocalDate now = LocalDate.now();
        String currentMonth = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String startMonth = now.minusMonths(5).format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // 如果前端传了 currentMonth，用于销售/收缴等时间相关查询
        if (params != null && params.get("currentMonth") != null && !params.get("currentMonth").toString().isEmpty()) {
            currentMonth = params.get("currentMonth").toString();
            try {
                LocalDate selected = LocalDate.parse(currentMonth + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                startMonth = selected.minusMonths(5).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            } catch (Exception ignored) {}
        }

        // 1. 出租率 — 用 LeaseRateVO 的 getter 取值
        Map<String, Object> leaseRateData = getLeaseRateAnalysis(params);
        List<?> byFloor = (List<?>) leaseRateData.get("byFloor");
        BigDecimal totalArea = BigDecimal.ZERO;
        BigDecimal rentedArea = BigDecimal.ZERO;
        if (byFloor != null) {
            for (Object obj : byFloor) {
                if (obj instanceof LeaseRateVO) {
                    LeaseRateVO item = (LeaseRateVO) obj;
                    totalArea = totalArea.add(item.getTotalArea() != null ? item.getTotalArea() : BigDecimal.ZERO);
                    rentedArea = rentedArea.add(item.getRentedArea() != null ? item.getRentedArea() : BigDecimal.ZERO);
                }
            }
        }
        result.put("totalArea", totalArea);
        result.put("rentedArea", rentedArea);
        result.put("leaseRate", totalArea.compareTo(BigDecimal.ZERO) > 0
                ? rentedArea.multiply(BigDecimal.valueOf(100)).divide(totalArea, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 2. 招商进度
        LeasingProgressVO leasing = getLeasingProgress(params);
        result.put("totalShops", leasing.getTotalShops());
        result.put("signRate", leasing.getSignRate());
        result.put("openRate", leasing.getOpenRate());
        result.put("progressDistribution", leasing.getProgressDistribution());

        // 3. 收缴率
        CollectionAlertVO collection = getCollectionAlert(params);
        result.put("totalReceivable", collection.getTotalReceivable());
        result.put("totalReceived", collection.getTotalReceived());
        result.put("overdueAmount", collection.getOverdueAmount());
        result.put("overdueCount", collection.getOverdueCount());
        result.put("collectionRate", collection.getTotalReceivable().compareTo(BigDecimal.ZERO) > 0
                ? collection.getTotalReceived().multiply(BigDecimal.valueOf(100))
                    .divide(collection.getTotalReceivable(), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 4. 销售额
        SalesEfficiencyVO sales = getSalesEfficiency(startMonth, currentMonth);
        result.put("totalSales", sales.getTotalSales());
        result.put("overallEfficiency", sales.getOverallEfficiency());
        result.put("momGrowth", sales.getMomGrowth());
        result.put("monthlyTrend", sales.getMonthlyTrend());

        // 5. 合同到期
        Map<String, Object> contractExpiry = getContractExpiry(new HashMap<>());
        result.put("contractExpiryBuckets", contractExpiry.get("buckets"));

        // 6. 逾期分布
        result.put("overdueBuckets", collection.getOverdueBuckets());

        return result;
    }
}
