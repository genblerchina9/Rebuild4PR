package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.kpi.KpiCalculator;
import com.mallmanagesystem.kpi.KpiCalculatorFactory;
import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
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
    private final KpiCalculatorFactory kpiCalculatorFactory;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;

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

        // E4: 出租率环比 — 最近6个月月度趋势
        List<Map<String, Object>> monthlyTrends = new ArrayList<>();
        LocalDate now = LocalDate.now();
        for (int i = 5; i >= 0; i--) {
            LocalDate monthDate = now.minusMonths(i);
            String yearMonth = monthDate.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            Map<String, Object> trendItem = reportMapper.selectLeaseRateMonthlySnapshot(yearMonth);
            if (trendItem != null) {
                trendItem.put("yearMonth", yearMonth);
                monthlyTrends.add(trendItem);
            }
        }
        // 计算环比变化
        for (int i = monthlyTrends.size() - 1; i >= 1; i--) {
            Map<String, Object> cur = monthlyTrends.get(i);
            Map<String, Object> prev = monthlyTrends.get(i - 1);
            BigDecimal curRate = toBigDecimal(cur.get("leaseRate"));
            BigDecimal prevRate = toBigDecimal(prev.get("leaseRate"));
            cur.put("momChange", curRate.subtract(prevRate));
        }
        if (!monthlyTrends.isEmpty()) {
            monthlyTrends.get(0).put("momChange", BigDecimal.ZERO);
        }
        result.put("monthlyTrends", monthlyTrends);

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

        // E2: 同比 + 环比
        if (!trends.isEmpty()) {
            // 环比：最近两个月对比
            if (trends.size() >= 2) {
                RevenueMonthlyVO.MonthlyTrend latestT = trends.get(trends.size() - 1);
                RevenueMonthlyVO.MonthlyTrend prevT = trends.get(trends.size() - 2);
                if (prevT.getReceivable().compareTo(BigDecimal.ZERO) > 0) {
                    vo.setMomGrowth(latestT.getReceivable().subtract(prevT.getReceivable())
                            .multiply(BigDecimal.valueOf(100))
                            .divide(prevT.getReceivable(), 1, RoundingMode.HALF_UP));
                }
            }
            // 同比：去年同期
            try {
                String lastYearEnd = LocalDate.parse(latestMonth + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        .minusYears(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));
                List<RevenueMonthlyVO.MonthlyTrend> lastYearTrends =
                        reportMapper.selectMonthlyRevenueTrend(lastYearEnd, lastYearEnd, buildingId);
                if (!lastYearTrends.isEmpty()) {
                    BigDecimal lastYearReceived = lastYearTrends.get(0).getReceived();
                    if (lastYearReceived.compareTo(BigDecimal.ZERO) > 0) {
                        vo.setYoyGrowth(vo.getTotalReceived().subtract(lastYearReceived)
                                .multiply(BigDecimal.valueOf(100))
                                .divide(lastYearReceived, 1, RoundingMode.HALF_UP));
                    }
                }
            } catch (Exception ignored) {}
        }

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

        // E3: 收缴率同比
        BigDecimal currentRate = BigDecimal.ZERO;
        if (vo.getTotalReceivable().compareTo(BigDecimal.ZERO) > 0) {
            currentRate = vo.getTotalReceived().multiply(BigDecimal.valueOf(100))
                    .divide(vo.getTotalReceivable(), 1, RoundingMode.HALF_UP);
        }
        try {
            LocalDate now = LocalDate.now();
            String currentMonth = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            String lastYearMonth = now.minusYears(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            Long buildingId = params != null && params.get("buildingId") != null
                    ? Long.valueOf(params.get("buildingId").toString()) : null;
            // 当月收入数据（应收/已收）
            List<RevenueMonthlyVO.MonthlyTrend> curTrend =
                    reportMapper.selectMonthlyRevenueTrend(currentMonth, currentMonth, buildingId);
            // 去年同月收入数据
            List<RevenueMonthlyVO.MonthlyTrend> lastTrend =
                    reportMapper.selectMonthlyRevenueTrend(lastYearMonth, lastYearMonth, buildingId);
            if (!curTrend.isEmpty() && !lastTrend.isEmpty()) {
                BigDecimal curRec = curTrend.get(0).getReceivable();
                BigDecimal curPaid = curTrend.get(0).getReceived();
                BigDecimal lastRec = lastTrend.get(0).getReceivable();
                BigDecimal lastPaid = lastTrend.get(0).getReceived();
                BigDecimal curCollectionRate = curRec.compareTo(BigDecimal.ZERO) > 0
                        ? curPaid.multiply(BigDecimal.valueOf(100)).divide(curRec, 1, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                BigDecimal lastCollectionRate = lastRec.compareTo(BigDecimal.ZERO) > 0
                        ? lastPaid.multiply(BigDecimal.valueOf(100)).divide(lastRec, 1, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                vo.setCollectionRateYoy(curCollectionRate.subtract(lastCollectionRate));
            }
        } catch (Exception ignored) {}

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

        // E6: 坪效同比 — 去年同期坪效
        try {
            LocalDate endDt = LocalDate.parse(endMonth + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String lastYearEnd = endDt.minusYears(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            String lastYearStart = endDt.minusYears(1).minusMonths(5).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            Map<String, Object> lastYearSummary = reportMapper.selectSalesSummary(lastYearStart, lastYearEnd);
            BigDecimal lastYearSales = toBigDecimal(lastYearSummary.get("totalSales"));
            BigDecimal lastYearArea = toBigDecimal(lastYearSummary.get("totalRentedArea"));
            BigDecimal lastYearEfficiency = lastYearArea.compareTo(BigDecimal.ZERO) > 0
                    ? lastYearSales.divide(lastYearArea, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            if (lastYearEfficiency.compareTo(BigDecimal.ZERO) > 0) {
                vo.setYoyGrowth(vo.getOverallEfficiency().subtract(lastYearEfficiency)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(lastYearEfficiency, 1, RoundingMode.HALF_UP));
            }
        } catch (Exception ignored) {}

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

        // E1: 同比 — 去年同期销售额
        try {
            LocalDate endDt = LocalDate.parse(endMonth + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String lastYearEndMonth = endDt.minusYears(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            String lastYearStartMonth = endDt.minusYears(1).minusMonths(11).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            Map<String, Object> lastYearSummary = reportMapper.selectSalesStatisticsSummary(lastYearStartMonth, lastYearEndMonth);
            BigDecimal lastYearSales = toBigDecimal(lastYearSummary.get("totalSales"));
            vo.setSamePeriodLastYear(lastYearSales);
            if (lastYearSales.compareTo(BigDecimal.ZERO) > 0) {
                vo.setYoyGrowth(vo.getMonthlySales().subtract(lastYearSales)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(lastYearSales, 1, RoundingMode.HALF_UP));
            }
        } catch (Exception ignored) {}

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

        // E5: 工单处理时长同比
        try {
            Map<String, Object> lastYearParams = new HashMap<>();
            LocalDate now = LocalDate.now();
            String lastYearStart = now.minusYears(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String lastYearEnd = now.minusYears(1).plusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            lastYearParams.put("startDate", lastYearStart);
            lastYearParams.put("endDate", lastYearEnd);
            if (params != null && params.get("buildingId") != null) {
                lastYearParams.put("buildingId", params.get("buildingId"));
            }
            Map<String, Object> lastYearMetrics = reportMapper.selectWorkOrderEfficiencyMetrics(lastYearParams);
            if (lastYearMetrics != null) {
                BigDecimal lastYearHandling = toBigDecimal(lastYearMetrics.get("avgHandlingHours"));
                BigDecimal curHandling = vo.getAvgHandlingHours();
                if (lastYearHandling.compareTo(BigDecimal.ZERO) > 0) {
                    vo.setAvgHandlingHoursYoy(curHandling.subtract(lastYearHandling)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(lastYearHandling, 1, RoundingMode.HALF_UP));
                }
            }
        } catch (Exception ignored) {}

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

    @Override
    public PlanningAnalysisVO getPlanningAnalysis(Map<String, Object> params) {
        PlanningAnalysisVO vo = new PlanningAnalysisVO();

        // 1. 规划vs实际明细（表格 + 对比图数据源）
        List<PlanningAnalysisVO.FloorBizDetail> details = reportMapper.selectPlanningVsActual(params);
        vo.setTableData(details);

        // 2. 计算 KPI
        PlanningAnalysisVO.Kpi kpi = new PlanningAnalysisVO.Kpi();
        int totalTargetCount = 0;
        int totalActualCount = 0;
        int coveredTypes = 0;
        BigDecimal totalDeviation = BigDecimal.ZERO;
        for (PlanningAnalysisVO.FloorBizDetail d : details) {
            int tc = d.getTargetCount() != null ? d.getTargetCount() : 0;
            int ac = d.getActualCount() != null ? d.getActualCount() : 0;
            totalTargetCount += tc;
            totalActualCount += ac;
            if (ac > 0) coveredTypes++;
            if (d.getDeviation() != null) {
                totalDeviation = totalDeviation.add(d.getDeviation().abs());
            }
            // 计算每行的完成率
            if (tc > 0) {
                d.setCompletionRate(BigDecimal.valueOf(ac * 100L)
                        .divide(BigDecimal.valueOf(tc), 1, RoundingMode.HALF_UP));
            } else {
                d.setCompletionRate(BigDecimal.ZERO);
            }
            // 计算每行的面积达成率
            BigDecimal ta = d.getTargetArea();
            BigDecimal aa = d.getActualArea();
            if (ta != null && ta.compareTo(BigDecimal.ZERO) > 0 && aa != null) {
                d.setAreaAchieveRate(aa.multiply(BigDecimal.valueOf(100))
                        .divide(ta, 1, RoundingMode.HALF_UP));
            } else {
                d.setAreaAchieveRate(BigDecimal.ZERO);
            }
        }
        kpi.setTotalShops(totalTargetCount);
        kpi.setCompletionRate(totalTargetCount > 0
                ? BigDecimal.valueOf(totalActualCount * 100L)
                    .divide(BigDecimal.valueOf(totalTargetCount), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        kpi.setCoverageRate(details.size() > 0
                ? BigDecimal.valueOf(coveredTypes * 100L)
                    .divide(BigDecimal.valueOf(details.size()), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        kpi.setAvgDeviation(details.size() > 0
                ? totalDeviation.divide(BigDecimal.valueOf(details.size()), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 首选品牌占比
        Map<String, Object> primaryParams = new HashMap<>(params);
        primaryParams.put("placementType", "PRIMARY");
        Integer primaryCount = reportMapper.selectPlacementCount(primaryParams);
        Integer totalPlacedCount = reportMapper.selectPlacementCount(params);
        kpi.setPrimaryPlacementRate(totalPlacedCount != null && totalPlacedCount > 0
                ? BigDecimal.valueOf(primaryCount != null ? primaryCount : 0 * 100L)
                    .divide(BigDecimal.valueOf(totalPlacedCount), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        kpi.setPlacedCount(totalPlacedCount != null ? totalPlacedCount : 0);
        vo.setKpi(kpi);

        // 3. 落位状态分布
        vo.setPlacementStatusDistribution(reportMapper.selectPlacementStatusDistribution(params));

        // 4. 品牌等级分布
        vo.setBrandLevelDistribution(reportMapper.selectPlacementBrandLevelDistribution(params));

        // 5. 构建楼层业态对比图数据（分组柱状图）
        Map<String, List<PlanningAnalysisVO.FloorBizDetail>> floorGrouped = new LinkedHashMap<>();
        for (PlanningAnalysisVO.FloorBizDetail d : details) {
            String key = d.getFloorName();
            if (!floorGrouped.containsKey(key)) {
                floorGrouped.put(key, new ArrayList<>());
            }
            floorGrouped.get(key).add(d);
        }
        List<PlanningAnalysisVO.FloorBizComparison> comparisonList = new ArrayList<>();
        for (Map.Entry<String, List<PlanningAnalysisVO.FloorBizDetail>> entry : floorGrouped.entrySet()) {
            PlanningAnalysisVO.FloorBizComparison comp = new PlanningAnalysisVO.FloorBizComparison();
            comp.setFloorName(entry.getKey());
            List<PlanningAnalysisVO.FloorBizItem> items = new ArrayList<>();
            for (PlanningAnalysisVO.FloorBizDetail d : entry.getValue()) {
                PlanningAnalysisVO.FloorBizItem item = new PlanningAnalysisVO.FloorBizItem();
                item.setBusinessTypeName(d.getBusinessTypeName());
                item.setBusinessTypeColor(d.getBusinessTypeColor());
                // 直接使用SQL返回的规划占比和实际占比
                item.setTargetRatio(d.getTargetRatio() != null ? d.getTargetRatio() : BigDecimal.ZERO);
                item.setActualRatio(d.getCurrentRatio() != null ? d.getCurrentRatio() : BigDecimal.ZERO);
                items.add(item);
            }
            comp.setItems(items);
            comparisonList.add(comp);
        }
        vo.setFloorBizComparison(comparisonList);

        // 6. 构建楼层业态面积堆叠图数据
        PlanningAnalysisVO.FloorBizStacked stacked = new PlanningAnalysisVO.FloorBizStacked();
        List<String> floors = new ArrayList<>(floorGrouped.keySet());
        stacked.setFloors(floors);

        // 收集所有业态
        Set<String> allBizTypes = new LinkedHashSet<>();
        for (PlanningAnalysisVO.FloorBizDetail d : details) {
            allBizTypes.add(d.getBusinessTypeName());
        }

        List<PlanningAnalysisVO.BizSeries> plannedSeries = new ArrayList<>();
        List<PlanningAnalysisVO.BizSeries> actualSeries = new ArrayList<>();
        for (String bizType : allBizTypes) {
            PlanningAnalysisVO.BizSeries planned = new PlanningAnalysisVO.BizSeries();
            planned.setBusinessType(bizType);
            List<BigDecimal> plannedData = new ArrayList<>();

            PlanningAnalysisVO.BizSeries actual = new PlanningAnalysisVO.BizSeries();
            actual.setBusinessType(bizType);
            List<BigDecimal> actualData = new ArrayList<>();

            for (String floor : floors) {
                PlanningAnalysisVO.FloorBizDetail match = null;
                for (PlanningAnalysisVO.FloorBizDetail d : floorGrouped.get(floor)) {
                    if (bizType.equals(d.getBusinessTypeName())) {
                        match = d;
                        break;
                    }
                }
                plannedData.add(match != null && match.getTargetArea() != null ? match.getTargetArea() : BigDecimal.ZERO);
                actualData.add(match != null && match.getActualArea() != null ? match.getActualArea() : BigDecimal.ZERO);
            }
            planned.setData(plannedData);
            actual.setData(actualData);
            plannedSeries.add(planned);
            actualSeries.add(actual);
        }
        stacked.setPlanned(plannedSeries);
        stacked.setActual(actualSeries);
        vo.setFloorBizStacked(stacked);

        return vo;
    }

    @Override
    public KpiPersonalVO getKpiPersonal(String roleKey, Long userId, String periodType, Integer year, Integer month) {
        KpiCalculator calculator = kpiCalculatorFactory.getCalculator(roleKey);
        if (calculator == null) {
            throw new RuntimeException("不支持的角色类型: " + roleKey);
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在: " + userId);
        }
        SysRole role = sysRoleMapper.selectRoleByKey(roleKey);

        List<KpiIndicatorVO> indicators = calculator.calculate(userId, user.getUsername(), periodType, year, month);

        double overallRate = calculateOverallRate(indicators);

        String period;
        if ("QUARTER".equals(periodType)) {
            int q = ((month - 1) / 3) + 1;
            period = year + "-Q" + q;
        } else {
            period = String.format("%d-%02d", year, month);
        }

        KpiPersonalVO vo = new KpiPersonalVO();
        vo.setUserId(userId);
        vo.setUserName(user.getRealname());
        vo.setRoleName(role != null ? role.getRoleName() : roleKey);
        vo.setPeriod(period);
        vo.setPeriodType(periodType);
        vo.setOverallRate(overallRate);
        vo.setIndicators(indicators);
        return vo;
    }

    @Override
    public List<KpiRankingVO> getKpiRanking(String roleKey, String periodType, Integer year, Integer month) {
        SysRole role = sysRoleMapper.selectRoleByKey(roleKey);
        if (role == null) {
            throw new RuntimeException("角色不存在: " + roleKey);
        }
        List<SysUser> users = sysUserMapper.selectUsersByRoleId(role.getId());
        if (users == null || users.isEmpty()) {
            return new ArrayList<>();
        }

        List<KpiRankingVO> rankingList = new ArrayList<>();
        for (SysUser user : users) {
            try {
                KpiCalculator calculator = kpiCalculatorFactory.getCalculator(roleKey);
                List<KpiIndicatorVO> indicators = calculator.calculate(user.getId(), user.getUsername(), periodType, year, month);
                double overallRate = calculateOverallRate(indicators);

                KpiRankingVO rankVO = new KpiRankingVO();
                rankVO.setUserId(user.getId());
                rankVO.setUserName(user.getRealname());
                rankVO.setOverallRate(overallRate);

                for (KpiIndicatorVO ind : indicators) {
                    if (!"%".equals(ind.getUnit())) {
                        rankVO.setCoreIndicatorName(ind.getIndicatorName());
                        rankVO.setCoreIndicatorValue(ind.getActualValue());
                        break;
                    }
                }
                rankingList.add(rankVO);
            } catch (Exception e) {
                log.warn("计算用户 {} KPI排名失败: {}", user.getRealname(), e.getMessage());
            }
        }

        rankingList.sort(new Comparator<KpiRankingVO>() {
            @Override
            public int compare(KpiRankingVO a, KpiRankingVO b) {
                return Double.compare(
                        b.getOverallRate() != null ? b.getOverallRate() : 0,
                        a.getOverallRate() != null ? a.getOverallRate() : 0);
            }
        });
        for (int i = 0; i < rankingList.size(); i++) {
            rankingList.get(i).setRank(i + 1);
        }
        return rankingList;
    }

    @Override
    public KpiOverviewVO getKpiOverview(String periodType, Integer year, Integer month) {
        KpiOverviewVO vo = new KpiOverviewVO();
        String period;
        if ("QUARTER".equals(periodType)) {
            int q = ((month - 1) / 3) + 1;
            period = year + "-Q" + q;
        } else {
            period = String.format("%d-%02d", year, month);
        }
        vo.setPeriod(period);
        vo.setPeriodType(periodType);

        String[] roleKeys = {"recruitment_manager", "operation_manager", "finance_manager", "property_supervisor"};
        List<KpiOverviewVO.RoleSummary> summaries = new ArrayList<>();

        for (String roleKey : roleKeys) {
            if (!kpiCalculatorFactory.hasCalculator(roleKey)) continue;
            SysRole role = sysRoleMapper.selectRoleByKey(roleKey);
            List<SysUser> users = role != null
                    ? sysUserMapper.selectUsersByRoleId(role.getId())
                    : new ArrayList<SysUser>();

            KpiOverviewVO.RoleSummary summary = new KpiOverviewVO.RoleSummary();
            summary.setRoleKey(roleKey);
            summary.setRoleName(role != null ? role.getRoleName() : roleKey);
            summary.setTeamSize(users != null ? users.size() : 0);

            if (users != null && !users.isEmpty()) {
                double totalRate = 0;
                int passed = 0;
                String bestName = "";
                double bestRateVal = -1;
                List<KpiOverviewVO.CoreIndicator> coreIndicators = new ArrayList<>();

                for (SysUser user : users) {
                    try {
                        KpiCalculator calc = kpiCalculatorFactory.getCalculator(roleKey);
                        List<KpiIndicatorVO> indicators = calc.calculate(user.getId(), user.getUsername(), periodType, year, month);
                        double rate = calculateOverallRate(indicators);
                        totalRate += rate;
                        if (rate >= 80) passed++;
                        if (rate > bestRateVal) {
                            bestRateVal = rate;
                            bestName = user.getRealname();
                        }
                        if (coreIndicators.isEmpty()) {
                            for (KpiIndicatorVO ind : indicators) {
                                KpiOverviewVO.CoreIndicator ci = new KpiOverviewVO.CoreIndicator();
                                ci.setName(ind.getIndicatorName());
                                ci.setValue(ind.getActualValue());
                                ci.setUnit(ind.getUnit());
                                coreIndicators.add(ci);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("计算角色 {} 用户 {} 总览KPI失败: {}", roleKey, user.getRealname(), e.getMessage());
                    }
                }
                summary.setOverallRate(users.isEmpty() ? 0 : Math.round(totalRate / users.size() * 10.0) / 10.0);
                summary.setTeamPassed(passed);
                summary.setBestPerformer(bestName);
                summary.setBestRate(bestRateVal > 0 ? Math.round(bestRateVal * 10.0) / 10.0 : 0);
                summary.setCoreIndicators(coreIndicators);
            }
            summaries.add(summary);
        }
        vo.setRoleSummaries(summaries);
        return vo;
    }

    private double calculateOverallRate(List<KpiIndicatorVO> indicators) {
        double totalRate = 0;
        int count = 0;
        for (KpiIndicatorVO ind : indicators) {
            if ("overall_achievement".equals(ind.getIndicatorKey())) continue;
            if (ind.getAchievementRate() != null) {
                totalRate += ind.getAchievementRate();
                count++;
            }
        }
        return count > 0 ? Math.round(totalRate / count * 10.0) / 10.0 : 0;
    }

    @Override
    public List<Map<String, Object>> getReceivableDetail(Map<String, Object> params) {
        return reportMapper.selectReceivableDetail(params);
    }

    @Override
    public List<Map<String, Object>> getContractLedger(Map<String, Object> params) {
        return reportMapper.selectContractLedger(params);
    }

    @Override
    public List<Map<String, Object>> getVacantAssetDetail(Map<String, Object> params) {
        return reportMapper.selectVacantAssetDetail(params);
    }

    @Override
    public List<Map<String, Object>> getAgingAnalysis(Map<String, Object> params) {
        return reportMapper.selectAgingAnalysis(params);
    }

    @Override
    public List<Map<String, Object>> getPaymentReconciliation(Map<String, Object> params) {
        return reportMapper.selectPaymentReconciliation(params);
    }

    @Override
    public List<Map<String, Object>> getRenewalWarning(Map<String, Object> params) {
        return reportMapper.selectRenewalWarning(params);
    }

    @Override
    public List<Map<String, Object>> getNegotiationDetail(Map<String, Object> params) {
        return reportMapper.selectNegotiationDetail(params);
    }

    @Override
    public List<Map<String, Object>> getSalesSummary(Map<String, Object> params) {
        return reportMapper.selectSalesSummaryDetail(params);
    }

    @Override
    public List<Map<String, Object>> getWorkOrderDetail(Map<String, Object> params) {
        return reportMapper.selectWorkOrderDetail(params);
    }

    @Override
    public List<Map<String, Object>> getDepositLedger(Map<String, Object> params) {
        return reportMapper.selectDepositLedger(params);
    }

    @Override
    public List<Map<String, Object>> getIntentionConversion(Map<String, Object> params) {
        return reportMapper.selectIntentionConversion(params);
    }

    @Override
    public List<Map<String, Object>> getRentSalesRatio(Map<String, Object> params) {
        return reportMapper.selectRentSalesRatio(params);
    }

    @Override
    public List<Map<String, Object>> getEnergyAllocation(Map<String, Object> params) {
        return reportMapper.selectEnergyAllocation(params);
    }

    @Override
    public List<Map<String, Object>> getOverdueDetail(Map<String, Object> params) {
        return reportMapper.selectOverdueDetail(params);
    }
}
