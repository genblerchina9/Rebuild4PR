package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("joint_settlement_fee")
public class JointSettlementFee implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("settlement_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long settlementId;

    @TableField("fee_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long feeItemId;

    @TableField("fee_item_code")
    private String feeItemCode;

    @TableField("fee_item_name")
    private String feeItemName;

    /** 费用属性: COST-记成本/FEE-记费用 */
    @TableField("fee_attribute")
    private String feeAttribute;

    /** 收款方式: DEDUCT-账扣/CASH-现金 */
    @TableField("collection_method")
    private String collectionMethod;

    @TableField("fee_description")
    private String feeDescription;

    @TableField("amount")
    private BigDecimal amount;

    /** 是否影响应付 */
    @TableField("affects_payable")
    private Boolean affectsPayable;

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

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
