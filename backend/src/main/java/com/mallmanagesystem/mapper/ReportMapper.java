package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.report.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
    List<LeaseRateVO> selectLeaseRateByFloor();

    /**
     * 按业态统计出租率
     */
    List<LeaseRateVO> selectLeaseRateByBusinessType();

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
     * 项目级招商进度分布统计
     */
    List<LeasingProgressVO.StatusCount> selectGlobalProgressDistribution();

    /**
     * 各楼层签约率
     */
    List<LeasingProgressVO.FloorSignRate> selectFloorSignRates();

    /**
     * 各业态签约情况
     */
    List<LeasingProgressVO.BusinessTypeSign> selectBusinessTypeSignStats();

    // ========== 租金收入月报 ==========

    /**
     * 月度收入趋势
     */
    List<RevenueMonthlyVO.MonthlyTrend> selectMonthlyRevenueTrend(
            @Param("startMonth") String startMonth,
            @Param("endMonth") String endMonth);

    /**
     * 费用项目构成
     */
    List<RevenueMonthlyVO.FeeItemBreakdown> selectFeeItemBreakdown(@Param("yearMonth") String yearMonth);

    /**
     * 各楼层收入
     */
    List<RevenueMonthlyVO.FloorRevenue> selectFloorRevenue(@Param("yearMonth") String yearMonth);

    // ========== 收缴与欠租 ==========

    /**
     * 收缴汇总统计
     */
    Map<String, Object> selectCollectionSummary();

    /**
     * 逾期天数分布
     */
    List<CollectionAlertVO.OverdueBucket> selectOverdueBuckets();
}
