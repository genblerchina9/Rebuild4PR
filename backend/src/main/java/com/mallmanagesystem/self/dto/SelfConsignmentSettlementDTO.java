package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfConsignmentSettlementDTO {
    private Long supplierId;
    private String supplierName;
    private String settlementMonth;
    private BigDecimal totalSales;
    private BigDecimal agreementPrice;
    private BigDecimal totalQuantity;
    private BigDecimal adjustmentAmount;
    private String remark;
}
