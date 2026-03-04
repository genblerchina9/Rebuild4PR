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
    Map<String, Object> getLeaseRateAnalysis();

    /**
     * 合同到期预警
     */
    Map<String, Object> getContractExpiry(Map<String, Object> params);

    /**
     * 招商进度总览
     */
    LeasingProgressVO getLeasingProgress();

    /**
     * 租金收入月报
     */
    RevenueMonthlyVO getRevenueMonthly(String startMonth, String endMonth);

    /**
     * 收缴率与欠租预警
     */
    CollectionAlertVO getCollectionAlert();
}
