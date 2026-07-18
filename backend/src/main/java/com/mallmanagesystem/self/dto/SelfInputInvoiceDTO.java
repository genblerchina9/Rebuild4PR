package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfInputInvoiceDTO {
    private Long id;
    private Long deptId;
    private String invoiceNo;
    private String invoiceCode;
    private String invoiceCategory;
    private Long supplierId;
    private String supplierName;
    private String sellerTaxNo;
    private BigDecimal grossAmount;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    private Long purchaseOrderId;
    private Long billId;
    private String invoiceDate;
    private String imageUrl;
    private String remark;
}
