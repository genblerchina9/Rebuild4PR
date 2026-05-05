package com.mallmanagesystem.self.report.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class R23ExecutiveDashboardVO {
    // KPI cards
    private BigDecimal totalRevenue;       // 本月总收入
    private BigDecimal revenueYoY;         // 同比变化率(%)
    private BigDecimal totalSales;         // 本月总销售
    private BigDecimal salesMoM;           // 环比变化率(%)
    private BigDecimal occupancyRate;      // 铺位出租率(%)
    private Integer activeShops;           // 在营铺位数
    private Integer totalShops;            // 总铺位数

    // Business mode share
    private List<BusinessModeShare> modeShares;

    // Monthly trend (last 12 months)
    private List<MonthlyTrend> monthlyTrends;

    // Alerts
    private List<AlertItem> alerts;

    @Data
    public static class BusinessModeShare {
        private String businessType;
        private String businessTypeName;
        private BigDecimal amount;
        private BigDecimal percentage;
    }

    @Data
    public static class MonthlyTrend {
        private String month;
        private BigDecimal jointAmount;
        private BigDecimal selfAmount;
        private BigDecimal leaseAmount;
        private BigDecimal totalAmount;
    }

    @Data
    public static class AlertItem {
        private String type;        // OVERDUE_BILL/EXPIRING_CONTRACT/LOW_STOCK
        private String message;
        private String severity;    // HIGH/MEDIUM/LOW
    }
}
