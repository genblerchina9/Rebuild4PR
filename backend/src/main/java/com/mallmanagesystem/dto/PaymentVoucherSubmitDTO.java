package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 付款凭证提交DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Data
public class PaymentVoucherSubmitDTO {

    /**
     * 账单ID
     */
    @NotNull(message = "账单ID不能为空")
    private Long planId;

    /**
     * 付款金额
     */
    @NotNull(message = "付款金额不能为空")
    @DecimalMin(value = "0.01", message = "付款金额必须大于0")
    private BigDecimal paidAmount;

    /**
     * 付款日期
     */
    private String paidDate;

    /**
     * 付款方式
     */
    @NotBlank(message = "付款方式不能为空")
    private String paymentMethod;

    /**
     * 凭证文件URL
     */
    @NotBlank(message = "凭证文件不能为空")
    private String fileUrl;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 备注
     */
    private String remark;
}
