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

    @Override
    public ConversionFunnelVO getConversionFunnel(Map<String, Object> params) {
        ConversionFunnelVO vo = new ConversionFunnelVO();

        // 洽谈记录数
        Integer negCount = reportMapper.selectNegotiationCount(params);
        vo.setNegotiationCount(negCount != null ? negCount : 0);

        // 意向各状态数量
        Map<String, Object> intentionCounts = reportMapper.selectIntentionStatusCounts(params);
        int total = toInteger(intentionCounts.get("total"));
        int active = toInteger(intentionCounts.get("active"));
        int converted = toInteger(intentionCounts.get("converted"));
        int lost = toInteger(intentionCounts.get("lost"));
        vo.setIntentionTotal(total);
        vo.setActiveIntentionCount(active);
        vo.setConvertedCount(converted);

        // 有效合同数
        Integer activeContractCount = reportMapper.selectActiveContractCount(params);
        vo.setActiveContractCount(activeContractCount != null ? activeContractCount : 0);

        // 整体转化率 = 已签约合同数 / 意向总数
        vo.setOverallConversionRate(total > 0
                ? BigDecimal.valueOf(converted).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 意向流失率 = (CANCELLED + EXPIRED) / 意向总数
        vo.setIntentionLossRate(total > 0
                ? BigDecimal.valueOf(lost).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 漏斗阶段
        List<ConversionFunnelVO.FunnelStage> stages = new ArrayList<>();
        stages.add(buildStage("洽谈记录", vo.getNegotiationCount(), vo.getNegotiationCount() > 0 ? vo.getNegotiationCount() : 1));
        stages.add(buildStage("意向总数", vo.getIntentionTotal(), vo.getNegotiationCount() > 0 ? vo.getNegotiationCount() : 1));
        stages.add(buildStage("有效意向", vo.getActiveIntentionCount(), vo.getIntentionTotal() > 0 ? vo.getIntentionTotal() : 1));
        stages.add(buildStage("已转化签约", vo.getConvertedCount(), vo.getActiveIntentionCount() > 0 ? vo.getActiveIntentionCount() : 1));
        stages.add(buildStage("合同生效", vo.getActiveContractCount(), vo.getConvertedCount() > 0 ? vo.getConvertedCount() : 1));
        vo.setStages(stages);

        // 各阶段转化率
        List<ConversionFunnelVO.ConversionRate> rates = new ArrayList<>();
        rates.add(buildRate("洽谈记录", "意向总数", div(vo.getIntentionTotal(), vo.getNegotiationCount())));
        rates.add(buildRate("意向总数", "有效意向", div(vo.getActiveIntentionCount(), vo.getIntentionTotal())));
        rates.add(buildRate("有效意向", "已转化签约", div(vo.getConvertedCount(), vo.getActiveIntentionCount())));
        rates.add(buildRate("已转化签约", "合同生效", div(vo.getActiveContractCount(), vo.getConvertedCount())));
        vo.setConversionRates(rates);

        return vo;
    }

    private ConversionFunnelVO.FunnelStage buildStage(String name, Integer count, Integer base) {
        ConversionFunnelVO.FunnelStage stage = new ConversionFunnelVO.FunnelStage();
        stage.setStageName(name);
        stage.setStageKey(name);
        stage.setCount(count != null ? count : 0);
        stage.setRatio(base > 0 ? BigDecimal.valueOf(count != null ? count : 0).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(base), 1, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        return stage;
    }

    private ConversionFunnelVO.ConversionRate buildRate(String from, String to, BigDecimal rate) {
        ConversionFunnelVO.ConversionRate r = new ConversionFunnelVO.ConversionRate();
        r.setFromStage(from);
        r.setToStage(to);
        r.setRate(rate);
        return r;
    }

    private BigDecimal div(int numerator, int denominator) {
        return denominator > 0 ? BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    @Override
    public BrandStructureVO getBrandStructure(Map<String, Object> params) {
        BrandStructureVO vo = new BrandStructureVO();

        // 业态面积分布
        List<BrandStructureVO.BusinessTypeArea> bizAreas = reportMapper.selectBusinessTypeAreaDistribution(params);
        BigDecimal totalArea = BigDecimal.ZERO;
        for (BrandStructureVO.BusinessTypeArea item : bizAreas) {
            totalArea = totalArea.add(item.getArea() != null ? item.getArea() : BigDecimal.ZERO);
        }
        for (BrandStructureVO.BusinessTypeArea item : bizAreas) {
            item.setAreaRatio(totalArea.compareTo(BigDecimal.ZERO) > 0
                    ? item.getArea().multiply(BigDecimal.valueOf(100)).divide(totalArea, 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
        }
        vo.setBusinessTypeAreas(bizAreas);

        // 品牌等级分布
        vo.setBrandGrades(reportMapper.selectBrandGradeDistribution(params));

        // 品牌类型分布
        List<BrandStructureVO.BrandType> brandTypes = reportMapper.selectBrandTypeDistribution(params);
        for (BrandStructureVO.BrandType item : brandTypes) {
            item.setAreaRatio(totalArea.compareTo(BigDecimal.ZERO) > 0
                    ? item.getArea().multiply(BigDecimal.valueOf(100)).divide(totalArea, 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
        }
        vo.setBrandTypes(brandTypes);

        // 汇总
        int totalContracts = 0;
        for (BrandStructureVO.BusinessTypeArea item : bizAreas) {
            totalContracts += item.getContractCount() != null ? item.getContractCount() : 0;
        }
        vo.setTotalContracts(totalContracts);
        vo.setTotalArea(totalArea);
        vo.setTotalShops(totalContracts);

        return vo;
    }

    @Override
    public SalesStatisticsVO getSalesStatistics(String startMonth, String endMonth) {
        // 默认最近12个月
        if (startMonth == null || endMonth == null) {
            LocalDate now = LocalDate.now();
            endMonth = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            startMonth = now.minusMonths(11).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        SalesStatisticsVO vo = new SalesStatisticsVO();

        // 汇总
        Map<String, Object> summary = reportMapper.selectSalesStatisticsSummary(startMonth, endMonth);
        vo.setMonthlySales(toBigDecimal(summary.get("totalSales")));
        vo.setReportedShopCount(toInteger(summary.get("reportedShopCount")));

        // 月度趋势
        List<SalesStatisticsVO.MonthlyTrend> trends = reportMapper.selectMonthlySalesStatisticsTrend(startMonth, endMonth);

        // 计算环比
        if (trends != null && trends.size() >= 2) {
            SalesStatisticsVO.MonthlyTrend latest = trends.get(trends.size() - 1);
            SalesStatisticsVO.MonthlyTrend prev = trends.get(trends.size() - 2);
            if (prev.getSalesAmount().compareTo(BigDecimal.ZERO) > 0) {
                vo.setMomGrowth(latest.getSalesAmount().subtract(prev.getSalesAmount())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(prev.getSalesAmount(), 1, RoundingMode.HALF_UP));
            }
        }
        vo.setMonthlyTrends(trends);

        // 业态销售额分布
        List<SalesStatisticsVO.BusinessTypeSales> bizSales = reportMapper.selectSalesStatisticsByBusinessType(startMonth, endMonth);
        BigDecimal totalSales = vo.getMonthlySales();
        for (SalesStatisticsVO.BusinessTypeSales item : bizSales) {
            item.setSalesRatio(totalSales.compareTo(BigDecimal.ZERO) > 0
                    ? item.getSalesAmount().multiply(BigDecimal.valueOf(100)).divide(totalSales, 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
        }
        vo.setSalesByBusinessType(bizSales);

        // TOP铺位和品牌
        vo.setTopShops(reportMapper.selectShopSalesTop(startMonth, endMonth, "DESC", 10));
        vo.setTopBrands(reportMapper.selectBrandSalesTop(startMonth, endMonth, 10));

        // 年度累计
        LocalDate now = LocalDate.now();
        String yearStart = now.format(DateTimeFormatter.ofPattern("yyyy")) + "-01";
        Map<String, Object> yearSummary = reportMapper.selectSalesStatisticsSummary(yearStart, endMonth);
        vo.setYearlySales(toBigDecimal(yearSummary.get("totalSales")));

        return vo;
    }

    @Override
    public OpeningProgressVO getOpeningProgress(Map<String, Object> params) {
        OpeningProgressVO vo = new OpeningProgressVO();

        // 状态分布
        List<OpeningProgressVO.StatusCount> distribution = reportMapper.selectOpeningStatusDistribution(params);
        vo.setStatusDistribution(distribution);

        // 计算各状态数量
        int total = 0;
        int renovating = 0;
        int pendingAcceptance = 0;
        int pendingOpening = 0;
        int opened = 0;
        for (OpeningProgressVO.StatusCount item : distribution) {
            total += item.getCount() != null ? item.getCount() : 0;
            String status = item.getStatus();
            if ("RENOVATING".equals(status)) renovating = item.getCount() != null ? item.getCount() : 0;
            if ("PENDING_ACCEPTANCE".equals(status)) pendingAcceptance = item.getCount() != null ? item.getCount() : 0;
            if ("PENDING_OPENING".equals(status)) pendingOpening = item.getCount() != null ? item.getCount() : 0;
            if ("OPENED".equals(status)) opened = item.getCount() != null ? item.getCount() : 0;
        }
        vo.setTotalCount(total);
        vo.setRenovatingCount(renovating);
        vo.setPendingAcceptanceCount(pendingAcceptance);
        vo.setPendingOpeningCount(pendingOpening);
        vo.setOpenedCount(opened);
        vo.setOpeningRate(total > 0
                ? BigDecimal.valueOf(opened).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 明细
        vo.setDetails(reportMapper.selectOpeningProgressDetails(params));

        return vo;
    }

    @Override
    public WorkOrderStatisticsVO getWorkOrderStatistics(Map<String, Object> params) {
        WorkOrderStatisticsVO vo = new WorkOrderStatisticsVO();

        // KPI
        Map<String, Object> kpi = reportMapper.selectWorkOrderStatisticsKPI(params);
        if (kpi != null) {
            vo.setTotalCount(toInteger(kpi.get("totalCount")));
            vo.setPendingCount(toInteger(kpi.get("pendingCount")));
            vo.setAssignedCount(toInteger(kpi.get("assignedCount")));
            vo.setInProgressCount(toInteger(kpi.get("inProgressCount")));
            vo.setCompletedCount(toInteger(kpi.get("completedCount")));
            vo.setClosedCount(toInteger(kpi.get("closedCount")));
            vo.setCancelledCount(toInteger(kpi.get("cancelledCount")));
            vo.setAvgHandlingHours(toBigDecimal(kpi.get("avgHandlingHours")));
            vo.setOnTimeRate(toBigDecimal(kpi.get("onTimeRate")));
            vo.setResponseRate(toBigDecimal(kpi.get("responseRate")));
        }

        // 状态分布
        vo.setStatusDistribution(reportMapper.selectWorkOrderStatusDistribution(params));

        // 明细
        vo.setDetails(reportMapper.selectWorkOrderDetails(params));

        return vo;
    }

    @Override
    public WorkOrderDistributionVO getWorkOrderDistribution(Map<String, Object> params) {
        WorkOrderDistributionVO vo = new WorkOrderDistributionVO();
        vo.setByStatus(reportMapper.selectWorkOrderByStatus(params));
        vo.setByPriority(reportMapper.selectWorkOrderByPriority(params));
        vo.setByOrderType(reportMapper.selectWorkOrderByOrderType(params));
        vo.setBySource(reportMapper.selectWorkOrderBySource(params));
        vo.setByBuilding(reportMapper.selectWorkOrderByBuilding(params));
        return vo;
    }

    @Override
    public WorkOrderEfficiencyVO getWorkOrderEfficiency(Map<String, Object> params) {
        WorkOrderEfficiencyVO vo = new WorkOrderEfficiencyVO();

        Map<String, Object> metrics = reportMapper.selectWorkOrderEfficiencyMetrics(params);
        if (metrics != null) {
            vo.setAvgResponseMinutes(toBigDecimal(metrics.get("avgResponseMinutes")));
            vo.setAvgHandlingHours(toBigDecimal(metrics.get("avgHandlingHours")));
            vo.setResponseRate(toBigDecimal(metrics.get("responseRate")));
            vo.setCompletionRate(toBigDecimal(metrics.get("completionRate")));
            vo.setOverdueCount(toInteger(metrics.get("overdueCount")));
            vo.setOverdueRate(toBigDecimal(metrics.get("overdueRate")));
        }

        // 合并完成趋势（按completed_at）和创建趋势（按create_time）
        List<WorkOrderEfficiencyVO.DailyTrend> completedTrend = reportMapper.selectWorkOrderDailyTrend(params);
        List<WorkOrderEfficiencyVO.DailyTrend> createdTrend = reportMapper.selectWorkOrderDailyCreatedTrend(params);
        Map<String, WorkOrderEfficiencyVO.DailyTrend> trendMap = new HashMap<>();
        for (WorkOrderEfficiencyVO.DailyTrend t : completedTrend) {
            trendMap.put(t.getDate(), t);
        }
        for (WorkOrderEfficiencyVO.DailyTrend t : createdTrend) {
            WorkOrderEfficiencyVO.DailyTrend existing = trendMap.get(t.getDate());
            if (existing != null) {
                existing.setCreatedCount(t.getCreatedCount());
            } else {
                t.setCreatedCount(t.getCreatedCount());
                t.setCompletedCount(0);
                trendMap.put(t.getDate(), t);
            }
        }
        List<WorkOrderEfficiencyVO.DailyTrend> merged = new ArrayList<>(trendMap.values());
        Collections.sort(merged, (a, b) -> a.getDate().compareTo(b.getDate()));
        vo.setDailyTrends(merged);

        return vo;
    }

    @Override
    public AdvertisingOverviewVO getAdvertisingOverview(Map<String, Object> params) {
        AdvertisingOverviewVO vo = new AdvertisingOverviewVO();

        Map<String, Object> kpi = reportMapper.selectAdvertisingKPI(params);
        if (kpi != null) {
            vo.setTotalCount(toInteger(kpi.get("totalCount")));
            vo.setAvailableCount(toInteger(kpi.get("availableCount")));
            vo.setRentedCount(toInteger(kpi.get("rentedCount")));
            vo.setMaintenanceCount(toInteger(kpi.get("maintenanceCount")));
            vo.setReservedCount(toInteger(kpi.get("reservedCount")));
            vo.setTotalArea(toBigDecimal(kpi.get("totalArea")));
            vo.setAvailableArea(toBigDecimal(kpi.get("availableArea")));
            vo.setTotalMonthlyRent(toBigDecimal(kpi.get("totalMonthlyRent")));
            vo.setAvgMonthlyRentPerArea(toBigDecimal(kpi.get("avgMonthlyRentPerArea")));
        }

        int total = vo.getTotalCount() != null ? vo.getTotalCount() : 0;
        int available = vo.getAvailableCount() != null ? vo.getAvailableCount() : 0;
        int rented = vo.getRentedCount() != null ? vo.getRentedCount() : 0;
        vo.setAvailableRate(total > 0
                ? BigDecimal.valueOf(available).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        vo.setRentedRate(total > 0
                ? BigDecimal.valueOf(rented).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        vo.setStatusDistribution(reportMapper.selectAdvertisingStatusDistribution(params));

        return vo;
    }

    @Override
    public AdvertisingAnalysisVO getAdvertisingAnalysis(Map<String, Object> params) {
        AdvertisingAnalysisVO vo = new AdvertisingAnalysisVO();
        vo.setByAdvertisingType(reportMapper.selectAdvertisingByType(params));
        vo.setByDisplayType(reportMapper.selectAdvertisingByDisplayType(params));
        vo.setByBuilding(reportMapper.selectAdvertisingByBuilding(params));
        vo.setTopByRent(reportMapper.selectAdvertisingTopByRent(params, 10));
        vo.setByFloor(reportMapper.selectAdvertisingByFloor(params));
        return vo;
    }
}
