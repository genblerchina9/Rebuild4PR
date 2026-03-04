package com.mallmanagesystem.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 工作台总览VO
 */
@Data
public class DashboardOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户主要角色 */
    private String role;

    /** KPI指标 (各角色共用字段集，前端按配置取值) */
    private KpiData kpi;

    /** 图表数据 */
    private Map<String, Object> chartData;

    @Data
    public static class KpiData implements Serializable {
        private static final long serialVersionUID = 1L;

        // 招商相关
        private BigDecimal signingRate;
        private Integer activeIntentions;
        private Integer newContractsThisMonth;
        private Integer vacantShops;
        private Integer totalShops;

        // 财务相关
        private BigDecimal monthlyReceivable;
        private BigDecimal monthlyReceived;
        private BigDecimal collectionRate;
        private BigDecimal overdueAmount;

        // 运营相关
        private Integer operatingMerchants;
        private Integer renovatingCount;
        private BigDecimal openingRate;
        private BigDecimal monthlySales;

        // 个人任务
        private Integer myTaskTotal;
        private Integer myTaskCompleted;
        private Integer myTaskDueThisWeek;
        private BigDecimal myCompletionRate;
    }
}
