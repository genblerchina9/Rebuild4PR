package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfInputInvoiceVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String invoiceNo;
    private String invoiceCode;
    private String invoiceCategory;
    private String invoiceCategoryLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private String sellerTaxNo;
    private BigDecimal grossAmount;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long purchaseOrderId;
    private String purchaseContractNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long billId;
    private String invoiceDate;
    private String status;
    private String statusLabel;
    private String verifyResult;
    private String verifyComment;
    private String verifiedBy;
    private String verifiedTime;
    private String imageUrl;
    private String remark;
    private String createBy;
    private String createTime;
}
