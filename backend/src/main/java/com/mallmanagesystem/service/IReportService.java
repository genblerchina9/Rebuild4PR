package com.mallmanagesystem.service;

import com.mallmanagesystem.vo.report.*;

import java.util.List;
import java.util.Map;

/**
 * 报表服务接口
 */
public interface IReportService {

    /**
     * 铺位台账总览
     */
    Map<String, Object> getShopLedger(Map<String, Object> params);

    /**
     * 出租率分析
     */
    Map<String, Object> getLeaseRateAnalysis(Map<String, Object> params);

    /**
     * 空置铺位明细
     */
    List<Map<String, Object>> getVacantShops(Map<String, Object> params);

    /**
     * 合同到期预警
     */
    Map<String, Object> getContractExpiry(Map<String, Object> params);

    /**
     * 招商进度总览
     */
    LeasingProgressVO getLeasingProgress(Map<String, Object> params);

    /**
     * 租金收入月报
     */
    RevenueMonthlyVO getRevenueMonthly(String startMonth, String endMonth, Long buildingId);

    /**
     * 收缴率与欠租预警
     */
    CollectionAlertVO getCollectionAlert(Map<String, Object> params);

    /**
     * 销售坪效分析
     */
    SalesEfficiencyVO getSalesEfficiency(String startMonth, String endMonth);

    /**
     * 租户经营异动监控
     */
    MerchantAnomalyVO getMerchantAnomaly(String currentMonth);

    /**
     * 总经理驾驶舱KPI
     */
    Map<String, Object> getDashboardKPI(Map<String, Object> params);

    /**
     * 意向转化漏斗
     */
    ConversionFunnelVO getConversionFunnel(Map<String, Object> params);

    /**
     * 品牌与业态结构
     */
    BrandStructureVO getBrandStructure(Map<String, Object> params);

    /**
     * 销售额统计
     */
    SalesStatisticsVO getSalesStatistics(String startMonth, String endMonth);

    /**
     * 开业筹备进度
     */
    OpeningProgressVO getOpeningProgress(Map<String, Object> params);

    /**
     * 物业工单统计
     */
    WorkOrderStatisticsVO getWorkOrderStatistics(Map<String, Object> params);

    /**
     * 物业工单分布分析
     */
    WorkOrderDistributionVO getWorkOrderDistribution(Map<String, Object> params);

    /**
     * 物业工单效率分析
     */
    WorkOrderEfficiencyVO getWorkOrderEfficiency(Map<String, Object> params);

    /**
     * 广告位经营概览
     */
    AdvertisingOverviewVO getAdvertisingOverview(Map<String, Object> params);

    /**
     * 广告位经营分析
     */
    AdvertisingAnalysisVO getAdvertisingAnalysis(Map<String, Object> params);

    /**
     * 业态规划及落位分析
     */
    PlanningAnalysisVO getPlanningAnalysis(Map<String, Object> params);

    /**
     * 个人KPI
     */
    KpiPersonalVO getKpiPersonal(String roleKey, Long userId, String periodType, Integer year, Integer month);

    /**
     * 团队排名
     */
    java.util.List<KpiRankingVO> getKpiRanking(String roleKey, String periodType, Integer year, Integer month);

    /**
     * 管理层总览
     */
    KpiOverviewVO getKpiOverview(String periodType, Integer year, Integer month);

    /**
     * 应收明细台账
     */
    List<Map<String, Object>> getReceivableDetail(Map<String, Object> params);

    /**
     * 合同台账
     */
    List<Map<String, Object>> getContractLedger(Map<String, Object> params);

    /**
     * 空置资产明细表
     */
    List<Map<String, Object>> getVacantAssetDetail(Map<String, Object> params);

    /**
     * 账龄分析表
     */
    List<Map<String, Object>> getAgingAnalysis(Map<String, Object> params);

    /**
     * 收款对账表
     */
    List<Map<String, Object>> getPaymentReconciliation(Map<String, Object> params);

    /**
     * 续签预警表
     */
    List<Map<String, Object>> getRenewalWarning(Map<String, Object> params);

    /**
     * 洽谈跟进明细表
     */
    List<Map<String, Object>> getNegotiationDetail(Map<String, Object> params);

    /**
     * 销售上报汇总表
     */
    List<Map<String, Object>> getSalesSummary(Map<String, Object> params);

    /**
     * 工单处理明细表
     */
    List<Map<String, Object>> getWorkOrderDetail(Map<String, Object> params);

    /**
     * 保证金台账
     */
    List<Map<String, Object>> getDepositLedger(Map<String, Object> params);

    /**
     * 意向转化明细表
     */
    List<Map<String, Object>> getIntentionConversion(Map<String, Object> params);

    /**
     * 租售比明细表
     */
    List<Map<String, Object>> getRentSalesRatio(Map<String, Object> params);

    /**
     * 能耗公摊分摊表
     */
    List<Map<String, Object>> getEnergyAllocation(Map<String, Object> params);

    /**
     * 逾期账款明细表
     */
    List<Map<String, Object>> getOverdueDetail(Map<String, Object> params);
}
