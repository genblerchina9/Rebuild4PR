package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 批量收款登记DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Data
public class BatchPaymentRegisterDTO {

    /**
     * 商户ID
     */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /**
     * 收款日期（yyyy-MM-dd）
     */
    @NotNull(message = "收款日期不能为空")
    private String paymentDate;

    /**
     * 收款方式
     */
    private String paymentMethod;

    /**
     * 银行回单号
     */
    private String bankReceiptNo;

    /**
     * 备注
     */
    private String remark;

    /**
     * 账单收款明细列表
     */
    @NotEmpty(message = "收款明细不能为空")
    @Valid
    private List<BillPaymentItem> billPayments;

    /**
     * 预收款冲抵总金额
     */
    private BigDecimal totalOffsetAmount;

    /**
     * 单笔账单收款明细
     */
    @Data
    public static class BillPaymentItem {

        /**
         * 账单ID（contract_payment_plan.id）
         */
        @NotNull(message = "账单ID不能为空")
        private Long planId;

        /**
         * 实收金额
         */
        @NotNull(message = "实收金额不能为空")
        @DecimalMin(value = "0", message = "实收金额不能为负数")
        private BigDecimal paidAmount;

        /**
         * 滞纳金
         */
        private BigDecimal lateFeeAmount;

        /**
         * 预收款冲抵金额
         */
        private BigDecimal offsetAmount;

        /**
         * 乐观锁版本（账单 update_time，用于并发校验）
         */
        private String updateTime;
    }
}
