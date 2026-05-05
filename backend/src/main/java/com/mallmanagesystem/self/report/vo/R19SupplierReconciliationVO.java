package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R19SupplierReconciliationVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private BigDecimal openingBalance;
    private BigDecimal purchaseAmount;
    private BigDecimal returnAmount;
    private BigDecimal paymentAmount;
    private BigDecimal closingBalance;
}
