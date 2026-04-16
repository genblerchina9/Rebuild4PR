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
}
