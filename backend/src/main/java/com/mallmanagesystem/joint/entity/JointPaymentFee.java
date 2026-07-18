package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营支付方式手续费实体
 *
 * @author system
 * @since 2026-03-28
 */
@Data
@TableName("joint_payment_fee")
public class JointPaymentFee implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 支付方式：WECHAT/ALIPAY/BANK/CASH */
    @TableField("payment_method")
    private String paymentMethod;

    /** 收费主体ID */
    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    /** 收费主体名称 */
    @TableField("sign_company_name")
    private String signCompanyName;

    /** 手续费率（%） */
    @TableField("fee_rate")
    private BigDecimal feeRate;

    /** 承担方： MERCHANT/MALL */
    @TableField("fee_bearer")
    private String feeBearer;

    /** 承担比例(%) */
    @TableField("bearer_ratio")
    private BigDecimal bearerRatio;

    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

}
