package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 收款登记DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
public class PaymentRegisterDTO {

    /**
     * 应付计划ID
     */
    @NotNull(message = "账单ID不能为空")
    private Long planId;

    /**
     * 收款金额
     */
    @NotNull(message = "收款金额不能为空")
    @DecimalMin(value = "0.01", message = "收款金额必须大于0")
    private BigDecimal paidAmount;

    /**
     * 滞纳金
     */
    private BigDecimal lateFeeAmount;

    /**
     * 收款日期
     */
    private String paidDate;

    /**
     * 收款方式
     */
    private String paymentMethod;

    /**
     * 备注
     */
    private String remark;
}
