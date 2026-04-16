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
}
