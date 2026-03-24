package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 收款登记提交DTO
 */
@Data
public class PaymentRecordSubmitDTO {

    /** 商户ID */
    private Long merchantId;

    /** 收款日期 */
    private String paymentDate;

    /** 付款方式 */
    private String paymentMethod;

    /** 银行回单号 */
    private String bankReceiptNo;

    /** 预收款冲抵总额 */
    private BigDecimal totalOffsetAmount;

    /** 备注 */
    private String remark;

    /** 账单收款明细 */
    private List<BillPaymentItem> billPayments;

    @Data
    public static class BillPaymentItem {
        /** 账单ID */
        private Long planId;
        /** 本次收款金额 */
        private BigDecimal paidAmount;
        /** 滞纳金 */
        private BigDecimal lateFeeAmount;
        /** 预收款冲抵金额 */
        private BigDecimal offsetAmount;
        /** 账单更新时间（乐观锁） */
        private String updateTime;
    }
}
