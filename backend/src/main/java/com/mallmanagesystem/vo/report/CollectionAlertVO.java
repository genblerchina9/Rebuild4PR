package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 收缴率与欠租预警VO
 */
@Data
public class CollectionAlertVO implements Serializable {

    private static final long serialVersionUID = 1L;

    // 汇总
    private BigDecimal totalReceivable;
    private BigDecimal totalReceived;
    private BigDecimal overdueAmount;
    private Integer overdueCount;
    private BigDecimal avgOverdueDays;

    /** 收缴率同比（百分点变化） */
    private BigDecimal collectionRateYoy;

    // 逾期天数分布
    private List<OverdueBucket> overdueBuckets;

    @Data
    public static class OverdueBucket implements Serializable {
        private static final long serialVersionUID = 1L;
        private String range;
        private Integer count;
        private BigDecimal amount;
    }
}
