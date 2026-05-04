package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class PartnerDashboardVO {

    // 基本信息
    private Long partnerId;
    private String merchantName;
    private String brandName;
    private String contractNo;
    private String settlementMode;
    private BigDecimal defaultCommissionRate;
    private String contractStart;
    private String contractEnd;

    // 当月销售
    private BigDecimal currentMonthSales;
    private BigDecimal currentMonthCommission;
    private BigDecimal currentMonthReturn;
    private Integer currentMonthOrders;

    // 年累计
    private BigDecimal ytdSales;
    private BigDecimal ytdCommission;
    private BigDecimal ytdGrossProfit;

    // 最近结算
    private String latestSettlementMonth;
    private String latestSettlementStatus;
    private BigDecimal latestPayableAmount;

    // 保底状态
    private Boolean guaranteeMet;
    private BigDecimal guaranteedSales;
    private BigDecimal actualSales;
    private BigDecimal shortfall;

    // 近 6 月趋势
    private List<MonthlyTrend> salesTrend;

    @Data
    public static class MonthlyTrend {
        private String month;
        private BigDecimal salesAmount;
        private BigDecimal commissionAmount;
    }
}
