package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseContractDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String contractNo;
    private Long supplierId;
    private String supplierName;
    private String purchaseMode;
    private String startDate;
    private String endDate;
    private String paymentTerms;
    private BigDecimal taxRate;
    private BigDecimal totalAmount;
    private String attachmentUrl;
    private String remark;
}
