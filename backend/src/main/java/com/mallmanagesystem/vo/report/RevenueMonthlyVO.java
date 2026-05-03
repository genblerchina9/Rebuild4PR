package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 租金收入月报VO
 */
@Data
public class RevenueMonthlyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    // 当月汇总
    private BigDecimal totalReceivable;
    private BigDecimal totalReceived;
    private BigDecimal outstanding;
    private BigDecimal collectionRate;

    /** 同比增长率（收入vs去年同月） */
    private BigDecimal yoyGrowth;

    /** 环比增长率（收入vs上月） */
    private BigDecimal momGrowth;

    // 月度趋势
    private List<MonthlyTrend> monthlyTrends;

    // 费用项目构成
    private List<FeeItemBreakdown> feeItemBreakdowns;

    // 各楼层收入
    private List<FloorRevenue> floorRevenues;

    @Data
    public static class MonthlyTrend implements Serializable {
        private static final long serialVersionUID = 1L;
        private String yearMonth;
        private BigDecimal receivable;
        private BigDecimal received;
    }

    @Data
    public static class FeeItemBreakdown implements Serializable {
        private static final long serialVersionUID = 1L;
        private String feeItemName;
        private BigDecimal amount;
    }

    @Data
    public static class FloorRevenue implements Serializable {
        private static final long serialVersionUID = 1L;
        private String floorName;
        private BigDecimal receivable;
        private BigDecimal received;
    }
}
