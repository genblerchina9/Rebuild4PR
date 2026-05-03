package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.report.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 报表数据Mapper
 */
@Mapper
public interface ReportMapper {

    // ========== 铺位台账 ==========

    /**
     * 铺位台账总览（含合同关联信息）
     */
    List<ShopLedgerVO> selectShopLedger(@Param("params") Map<String, Object> params);

    /**
     * 铺位台账汇总统计
     */
    Map<String, Object> selectShopLedgerSummary(@Param("params") Map<String, Object> params);

    // ========== 出租率分析 ==========

    /**
     * 按楼层统计出租率
     */
    List<LeaseRateVO> selectLeaseRateByFloor(@Param("params") Map<String, Object> params);

    /**
     * 按业态统计出租率
     */
    List<LeaseRateVO> selectLeaseRateByBusinessType(@Param("params") Map<String, Object> params);

    /** E4: 月度出租率快照（基于合同快照近似） */
    Map<String, Object> selectLeaseRateMonthlySnapshot(@Param("yearMonth") String yearMonth);

    /**
     * 空置铺位明细
     */
    List<Map<String, Object>> selectVacantShops(@Param("params") Map<String, Object> params);

    // ========== 合同到期预警 ==========

    /**
     * 合同到期预警列表
     */
    List<ContractExpiryVO> selectContractExpiry(@Param("params") Map<String, Object> params);

    /**
     * 合同到期分段统计
     */
    List<Map<String, Object>> selectContractExpiryBuckets();

    // ========== 招商进度 ==========

    /**
     * 剩余可租面积
     */
    BigDecimal selectRemainingRentableArea(@Param("params") Map<String, Object> params);

    /**
     * 空置铺位数量
     */
    Integer selectVacantShopCount(@Param("params") Map<String, Object> params);

    /**
     * 平均签约周期（天）
     */
    BigDecimal selectAvgSigningCycle();

    /**
     * 项目级招商进度分布统计
     */
    List<LeasingProgressVO.StatusCount> selectGlobalProgressDistribution(@Param("params") Map<String, Object> params);

    /**
     * 各楼层签约率
     */
    List<LeasingProgressVO.FloorSignRate> selectFloorSignRates(@Param("params") Map<String, Object> params);

    /**
     * 各业态签约情况
     */
    List<LeasingProgressVO.BusinessTypeSign> selectBusinessTypeSignStats(@Param("params") Map<String, Object> params);

    // ========== 租金收入月报 ==========

    /**
     * 月度收入趋势
     */
    List<RevenueMonthlyVO.MonthlyTrend> selectMonthlyRevenueTrend(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth,
            @Param("buildingId") Long buildingId);

    /**
     * 费用项目构成
     */
    List<RevenueMonthlyVO.FeeItemBreakdown> selectFeeItemBreakdown(@Param("yearMonth") String yearMonth, @Param("buildingId") Long buildingId);

    /**
     * 各楼层收入
     */
    List<RevenueMonthlyVO.FloorRevenue> selectFloorRevenue(@Param("yearMonth") String yearMonth, @Param("buildingId") Long buildingId);

    // ========== 销售坪效分析 ==========

    /**
     * 业态销售额统计
     */
    List<SalesEfficiencyVO.BusinessTypeSales> selectSalesByBusinessType(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    /**
     * 铺位坪效排名
     */
    List<SalesEfficiencyVO.ShopEfficiency> selectShopEfficiencyRank(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth,
            @Param("orderBy") String orderBy,
            @Param("limit") Integer limit);

    /**
     * 月度销售趋势
     */
    List<SalesEfficiencyVO.MonthlySalesTrend> selectMonthlySalesTrend(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    /**
     * 销售汇总
     */
    Map<String, Object> selectSalesSummary(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    // ========== 租户异动监控 ==========

    /**
     * 销售下滑租户
     */
    List<MerchantAnomalyVO.AnomalyMerchant> selectDecliningMerchants(
            @Param("currentMonth") String currentMonth,
            @Param("previousMonth") String previousMonth,
            @Param("threshold") BigDecimal threshold);

    /**
     * 坪效预警租户
     */
    List<MerchantAnomalyVO.AnomalyMerchant> selectLowEfficiencyMerchants(
            @Param("currentMonth") String currentMonth,
            @Param("threshold") BigDecimal threshold);

    /**
     * 经营健康度分布
     */
    List<MerchantAnomalyVO.HealthDistribution> selectHealthDistribution(
            @Param("currentMonth") String currentMonth);

    // ========== 收缴与欠租 ==========

    /**
     * 收缴汇总统计
     */
    Map<String, Object> selectCollectionSummary(@Param("params") Map<String, Object> params);

    /**
     * 逾期天数分布
     */
    List<CollectionAlertVO.OverdueBucket> selectOverdueBuckets(@Param("params") Map<String, Object> params);

    // ========== 意向转化漏斗 ==========

    /**
     * 洽谈记录数
     */
    Integer selectNegotiationCount(@Param("params") Map<String, Object> params);

    /**
     * 意向各状态数量
     */
    Map<String, Object> selectIntentionStatusCounts(@Param("params") Map<String, Object> params);

    /**
     * 已转化签约数（意向已转合同）
     */
    Integer selectConvertedIntentionCount(@Param("params") Map<String, Object> params);

    /**
     * 有效合同数
     */
    Integer selectActiveContractCount(@Param("params") Map<String, Object> params);

    // ========== 品牌与业态结构 ==========

    /**
     * 业态面积分布
     */
    List<BrandStructureVO.BusinessTypeArea> selectBusinessTypeAreaDistribution(@Param("params") Map<String, Object> params);

    /**
     * 品牌等级分布
     */
    List<BrandStructureVO.BrandGrade> selectBrandGradeDistribution(@Param("params") Map<String, Object> params);

    /**
     * 品牌类型分布（主力店/次主力/标准铺）
     */
    List<BrandStructureVO.BrandType> selectBrandTypeDistribution(@Param("params") Map<String, Object> params);

    // ========== 销售额统计 ==========

    /**
     * 月度销售趋势
     */
    List<SalesStatisticsVO.MonthlyTrend> selectMonthlySalesStatisticsTrend(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    /**
     * 业态销售额分布
     */
    List<SalesStatisticsVO.BusinessTypeSales> selectSalesStatisticsByBusinessType(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    /**
     * 铺位销售额TOP
     */
    List<SalesStatisticsVO.ShopSales> selectShopSalesTop(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth,
            @Param("orderBy") String orderBy,
            @Param("limit") Integer limit);

    /**
     * 品牌销售额TOP
     */
    List<SalesStatisticsVO.BrandSales> selectBrandSalesTop(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth,
            @Param("limit") Integer limit);

    /**
     * 销售额汇总
     */
    Map<String, Object> selectSalesStatisticsSummary(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    // ========== 开业筹备进度 ==========

    /**
     * 筹备进度各状态数量
     */
    List<OpeningProgressVO.StatusCount> selectOpeningStatusDistribution(@Param("params") Map<String, Object> params);

    /**
     * 筹备明细列表
     */
    List<OpeningProgressVO.RenovationDetail> selectOpeningProgressDetails(@Param("params") Map<String, Object> params);

    // ========== 物业工单统计 ==========

    /**
     * 工单统计KPI
     */
    Map<String, Object> selectWorkOrderStatisticsKPI(@Param("params") Map<String, Object> params);

    /**
     * 工单状态分布
     */
    List<WorkOrderStatisticsVO.StatusCount> selectWorkOrderStatusDistribution(@Param("params") Map<String, Object> params);

    /**
     * 工单明细列表
     */
    List<WorkOrderStatisticsVO.WorkOrderDetail> selectWorkOrderDetails(@Param("params") Map<String, Object> params);

    // ========== 物业工单分布 ==========

    /**
     * 按优先级分布
     */
    List<WorkOrderDistributionVO.DimensionCount> selectWorkOrderByPriority(@Param("params") Map<String, Object> params);

    /**
     * 按工单类型分布
     */
    List<WorkOrderDistributionVO.DimensionCount> selectWorkOrderByOrderType(@Param("params") Map<String, Object> params);

    /**
     * 按来源分布
     */
    List<WorkOrderDistributionVO.DimensionCount> selectWorkOrderBySource(@Param("params") Map<String, Object> params);

    /**
     * 按楼栋分布
     */
    List<WorkOrderDistributionVO.DimensionCount> selectWorkOrderByBuilding(@Param("params") Map<String, Object> params);

    /**
     * 按状态分布
     */
    List<WorkOrderDistributionVO.DimensionCount> selectWorkOrderByStatus(@Param("params") Map<String, Object> params);

    // ========== 物业工单效率 ==========

    /**
     * 工单效率指标
     */
    Map<String, Object> selectWorkOrderEfficiencyMetrics(@Param("params") Map<String, Object> params);

    /**
     * 工单每日趋势(近30天)
     */
    List<WorkOrderEfficiencyVO.DailyTrend> selectWorkOrderDailyTrend(@Param("params") Map<String, Object> params);

    /**
     * 工单每日创建趋势(近30天)
     */
    List<WorkOrderEfficiencyVO.DailyTrend> selectWorkOrderDailyCreatedTrend(@Param("params") Map<String, Object> params);

    // ========== 广告位经营概览 ==========

    /**
     * 广告位KPI
     */
    Map<String, Object> selectAdvertisingKPI(@Param("params") Map<String, Object> params);

    /**
     * 广告位状态分布
     */
    List<AdvertisingOverviewVO.StatusCount> selectAdvertisingStatusDistribution(@Param("params") Map<String, Object> params);

    // ========== 广告位经营分析 ==========

    /**
     * 按广告位类型分布
     */
    List<AdvertisingAnalysisVO.DimensionCount> selectAdvertisingByType(@Param("params") Map<String, Object> params);

    /**
     * 按展示形式分布
     */
    List<AdvertisingAnalysisVO.DimensionCount> selectAdvertisingByDisplayType(@Param("params") Map<String, Object> params);

    /**
     * 按楼栋分布
     */
    List<AdvertisingAnalysisVO.DimensionCount> selectAdvertisingByBuilding(@Param("params") Map<String, Object> params);

    /**
     * 按月租TOP10
     */
    List<AdvertisingAnalysisVO.AdSpaceTop> selectAdvertisingTopByRent(
            @Param("params") Map<String, Object> params,
            @Param("limit") Integer limit);

    /**
     * 按楼层分布
     */
    List<AdvertisingAnalysisVO.DimensionCount> selectAdvertisingByFloor(@Param("params") Map<String, Object> params);

    // ========== 业态规划及落位分析 ==========

    /**
     * 规划vs实际对比明细（表格 + KPI + 对比图数据源）
     */
    List<PlanningAnalysisVO.FloorBizDetail> selectPlanningVsActual(@Param("params") Map<String, Object> params);

    /**
     * 品牌落位状态分布
     */
    List<PlanningAnalysisVO.PlacementStatusCount> selectPlacementStatusDistribution(@Param("params") Map<String, Object> params);

    /**
     * 落位品牌等级分布
     */
    List<PlanningAnalysisVO.BrandLevelCount> selectPlacementBrandLevelDistribution(@Param("params") Map<String, Object> params);

    /**
     * 有效落位总数（含placement_type筛选）
     */
    Integer selectPlacementCount(@Param("params") Map<String, Object> params);

    // ========== KPI考核报表 ==========

    // --- 招商经理 KPI ---

    Integer selectIntentionCountByUser(@Param("usernames") List<String> usernames,
                                       @Param("startDate") String startDate,
                                       @Param("endDate") String endDate);

    Integer selectNegotiationCountByUser(@Param("usernames") List<String> usernames,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate);

    Integer selectContractCountByUser(@Param("userId") Long userId,
                                       @Param("startDate") String startDate,
                                       @Param("endDate") String endDate);

    BigDecimal selectContractAreaByUser(@Param("userId") Long userId,
                                         @Param("startDate") String startDate,
                                         @Param("endDate") String endDate);

    BigDecimal selectContractRentByUser(@Param("userId") Long userId,
                                         @Param("startDate") String startDate,
                                         @Param("endDate") String endDate);

    Integer selectBrandCountByUser(@Param("userId") Long userId,
                                    @Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    Integer selectConvertedIntentionByUser(@Param("usernames") List<String> usernames,
                                            @Param("startDate") String startDate,
                                            @Param("endDate") String endDate);

    Integer selectTotalFollowedIntentionByUser(@Param("usernames") List<String> usernames,
                                                @Param("startDate") String startDate,
                                                @Param("endDate") String endDate);

    // --- 招商经理 KPI（全量，不按用户过滤） ---

    Integer selectIntentionCountAll(@Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    Integer selectNegotiationCountAll(@Param("startDate") String startDate,
                                      @Param("endDate") String endDate);

    Integer selectContractCountAll(@Param("startDate") String startDate,
                                   @Param("endDate") String endDate);

    BigDecimal selectContractAreaAll(@Param("startDate") String startDate,
                                     @Param("endDate") String endDate);

    BigDecimal selectContractRentAll(@Param("startDate") String startDate,
                                     @Param("endDate") String endDate);

    Integer selectBrandCountAll(@Param("startDate") String startDate,
                                @Param("endDate") String endDate);

    Integer selectConvertedIntentionAll(@Param("startDate") String startDate,
                                        @Param("endDate") String endDate);

    // --- 运营经理 KPI ---

    Map<String, Object> selectSalesComplianceStats(@Param("startDate") String startDate,
                                                     @Param("endDate") String endDate);

    BigDecimal selectAvgEfficiency(@Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    BigDecimal selectSalesGrowthRate(@Param("currentStart") String currentStart,
                                      @Param("currentEnd") String currentEnd,
                                      @Param("prevStart") String prevStart,
                                      @Param("prevEnd") String prevEnd);

    Map<String, Object> selectAnomalyHandlingStats(@Param("startDate") String startDate,
                                                     @Param("endDate") String endDate);

    Map<String, Object> selectOpeningCompletionStats(@Param("startDate") String startDate,
                                                       @Param("endDate") String endDate);

    // --- 财务经理 KPI ---

    Map<String, Object> selectCollectionStats(@Param("startDate") String startDate,
                                                @Param("endDate") String endDate);

    Map<String, Object> selectOverdueHandlingStats(@Param("startDate") String startDate,
                                                     @Param("endDate") String endDate);

    Map<String, Object> selectFeeGenerationStats(@Param("year") Integer year,
                                                   @Param("month") Integer month);

    Map<String, Object> selectRevenueAchievementStats(@Param("startDate") String startDate,
                                                        @Param("endDate") String endDate);

    Map<String, Object> selectDepositCollectionStats(@Param("startDate") String startDate,
                                                       @Param("endDate") String endDate);

    // --- 物业 KPI ---

    Integer selectWorkOrderCompletedByUser(@Param("userId") Long userId,
                                            @Param("startDate") String startDate,
                                            @Param("endDate") String endDate);

    Map<String, Object> selectWorkOrderCompletionStats(@Param("userId") Long userId,
                                                         @Param("startDate") String startDate,
                                                         @Param("endDate") String endDate);

    BigDecimal selectAvgResponseTime(@Param("userId") Long userId,
                                      @Param("startDate") String startDate,
                                      @Param("endDate") String endDate);

    BigDecimal selectAvgHandleTime(@Param("userId") Long userId,
                                    @Param("startDate") String startDate,
                                    @Param("endDate") String endDate);

    Map<String, Object> selectUrgentCompletionStats(@Param("userId") Long userId,
                                                      @Param("startDate") String startDate,
                                                      @Param("endDate") String endDate);

    // --- 物业 KPI（全量，不按用户过滤） ---

    Integer selectWorkOrderCompletedAll(@Param("startDate") String startDate,
                                        @Param("endDate") String endDate);

    Map<String, Object> selectWorkOrderCompletionAll(@Param("startDate") String startDate,
                                                      @Param("endDate") String endDate);

    BigDecimal selectAvgResponseTimeAll(@Param("startDate") String startDate,
                                         @Param("endDate") String endDate);

    BigDecimal selectAvgHandleTimeAll(@Param("startDate") String startDate,
                                       @Param("endDate") String endDate);

    Map<String, Object> selectUrgentCompletionAll(@Param("startDate") String startDate,
                                                    @Param("endDate") String endDate);

    // --- 排名汇总 ---

    List<Map<String, Object>> selectRecruitmentUserSummary(
            @Param("usernames") List<String> usernames,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate);

    List<Map<String, Object>> selectPropertyUserSummary(
            @Param("startDate") String startDate,
            @Param("endDate") String endDate);

    // ========== P0: 新增报表 ==========

    List<Map<String, Object>> selectReceivableDetail(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectContractLedger(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectVacantAssetDetail(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectAgingAnalysis(@Param("params") Map<String, Object> params);

    // ========== P1: 新增报表 ==========

    List<Map<String, Object>> selectPaymentReconciliation(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectRenewalWarning(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectNegotiationDetail(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectSalesSummaryDetail(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectWorkOrderDetail(@Param("params") Map<String, Object> params);

    // ========== P2: 新增报表 ==========

    List<Map<String, Object>> selectDepositLedger(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectIntentionConversion(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectRentSalesRatio(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectEnergyAllocation(@Param("params") Map<String, Object> params);

    List<Map<String, Object>> selectOverdueDetail(@Param("params") Map<String, Object> params);
}
