package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 保证金统计汇总VO
 */
@Data
public class DepositSummaryVO {

    /** 各状态统计 */
    private List<StatusSummary> statusSummary;

    /** 总计 */
    private TotalSummary total;

    @Data
    public static class StatusSummary {
        private String status;
        private String statusName;
        private Integer count;
        private BigDecimal totalAmount;
        private BigDecimal deductedAmount;
        private BigDecimal refundedAmount;
        private BigDecimal balance;
    }

    @Data
    public static class TotalSummary {
        private Integer totalCount;
        private BigDecimal totalAmount;
        private BigDecimal totalDeducted;
        private BigDecimal totalRefunded;
        private BigDecimal totalBalance;
    }
}
