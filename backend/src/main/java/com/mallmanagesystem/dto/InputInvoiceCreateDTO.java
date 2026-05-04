package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InputInvoiceCreateDTO {

    private String invoiceNo;

    private String invoiceCode;

    /** ORDINARY-普票/SPECIAL-专票 */
    private String invoiceCategory;

    /** 开票方ID */
    private Long partnerId;

    private String sellerName;

    private String sellerTaxNo;

    /** 价税合计 */
    private BigDecimal grossAmount;

    private BigDecimal taxRate;

    private BigDecimal taxAmount;

    private BigDecimal netAmount;

    private Long deptId;

    private Long contractId;

    /** 关联应付账单ID（可选，核验时自动匹配） */
    private Long billId;

    /** 开票日期，格式 yyyy-MM-dd */
    private String invoiceDate;

    /** 发票影像URL */
    private String imageUrl;

    private String remark;
}