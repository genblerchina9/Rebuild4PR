package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 销售支付明细DTO
 */
@Data
public class SalesPaymentDTO {

    /** 支付方式编码 */
    private String paymentMethodCode;

    /** 金额 */
    private BigDecimal amount;
}
