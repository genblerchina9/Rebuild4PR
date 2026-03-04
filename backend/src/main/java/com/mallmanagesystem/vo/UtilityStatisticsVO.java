package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UtilityStatisticsVO {
    private Integer pendingCount;
    private Integer confirmedCount;
    private Integer feeGeneratedCount;
    private Integer abnormalCount;
    private BigDecimal totalUsage;
    private BigDecimal totalFeeAmount;
}
