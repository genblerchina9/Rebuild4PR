package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("joint_settlement_item")
public class JointSettlementItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("settlement_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long settlementId;

    @TableField("product_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    @TableField("product_code")
    private String productCode;

    @TableField("product_name")
    private String productName;

    @TableField("sales_dept")
    private String salesDept;

    @TableField("sales_quantity")
    private BigDecimal salesQuantity;

    @TableField("sales_amount")
    private BigDecimal salesAmount;

    @TableField("discount_amount")
    private BigDecimal discountAmount;

    @TableField("coupon_amount")
    private BigDecimal couponAmount;

    /** 扣率(%) */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /** 含税结算金额 = 销售额 × (1 - 扣率) */
    @TableField("taxed_settlement")
    private BigDecimal taxedSettlement;

    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 税金 = 含税结算 - 去税结算 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税结算金额 = 含税结算 / (1 + 税率) */
    @TableField("untaxed_settlement")
    private BigDecimal untaxedSettlement;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
