package com.mallmanagesystem.self.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPayableSummaryVO {
    private BigDecimal totalPayable;
    private BigDecimal totalPaid;
    private BigDecimal totalUnpaid;
    private BigDecimal overdueAmount;
}
