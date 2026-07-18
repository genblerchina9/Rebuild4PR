package com.mallmanagesystem.joint.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 支付方式手续费DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointPaymentFeeDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    /** 支付方式： WECHAT/ALIPAY/BANK/CASH */
    @NotNull(message = "支付方式不能为空")
    private String paymentMethod;
    /** 手续费率（%) */
    @NotNull(message = "手续费率不能为空")
    @DecimalMin(value = "0", message = "手续费率不能小于0")
    @DecimalMax(value = "100", message = "手续费率不能大于100")
    private BigDecimal feeRate;
    /** 承担方： MERCHANT/MALL */
    @NotNull(message = "承担方不能为空")
    private String feeBearer;
    /** 承担比例(%) */
    private BigDecimal bearerRatio;
    /** 收费主体ID */
    private Long signCompanyId;
    /** 收费主体名称 */
    private String signCompanyName;
}
