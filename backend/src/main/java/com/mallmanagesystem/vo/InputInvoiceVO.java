package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InputInvoiceVO {

    private Long id;

    private String invoiceNo;

    private String invoiceCode;

    private String invoiceCategory;

    private Long partnerId;

    private String sellerName;

    private String sellerTaxNo;

    private BigDecimal grossAmount;

    private BigDecimal taxRate;

    private BigDecimal taxAmount;

    private BigDecimal netAmount;

    private String businessMode;

    private Long deptId;

    private Long contractId;

    private Long billId;

    private String invoiceDate;

    private String status;

    private String verifyResult;

    private String verifyComment;

    private String verifiedBy;

    private String verifiedTime;

    private String imageUrl;

    private String remark;

    private String createBy;

    private String createTime;

    /** 关联账单的含税金额（核验对比用） */
    private BigDecimal billGrossAmount;

    /** 差额 = 发票含税金额 - 账单含税金额 */
    private BigDecimal differenceAmount;
}