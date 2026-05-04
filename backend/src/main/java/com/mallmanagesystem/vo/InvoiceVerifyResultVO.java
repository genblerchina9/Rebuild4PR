package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InvoiceVerifyResultVO {

    private Long invoiceId;

    /** MATCH-匹配/MISMATCH-不匹配 */
    private String verifyResult;

    /** 发票金额 */
    private BigDecimal invoiceAmount;

    /** 账单金额 */
    private BigDecimal billAmount;

    /** 差额 */
    private BigDecimal difference;

    /** 匹配的账单ID */
    private Long matchedBillId;

    /** 说明 */
    private String message;
}