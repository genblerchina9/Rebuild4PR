package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 账单费用调整请求DTO
 */
@Data
public class BillAdjustDTO {

    /**
     * 调整类型: INCREASE-增加, DECREASE-减少
     */
    @NotBlank(message = "调整类型不能为空")
    private String adjustType;

    /**
     * 调整金额
     */
    @NotNull(message = "调整金额不能为空")
    @DecimalMin(value = "0.01", message = "调整金额必须大于0")
    private BigDecimal adjustAmount;

    /**
     * 调整原因
     */
    private String adjustReason;
}
