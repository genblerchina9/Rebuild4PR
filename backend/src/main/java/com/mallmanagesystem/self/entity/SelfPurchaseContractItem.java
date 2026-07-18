package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_purchase_contract_item")
public class SelfPurchaseContractItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    @TableField("product_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    @TableField("product_code")
    private String productCode;

    @TableField("sku_code")
    private String skuCode;

    @TableField("product_name")
    private String productName;

    @TableField("specification")
    private String specification;

    @TableField("unit")
    private String unit;

    @TableField("retail_price")
    private BigDecimal retailPrice;

    @TableField("tax_inclusive_price")
    private BigDecimal taxInclusivePrice;

    @TableField("tax_exclusive_price")
    private BigDecimal taxExclusivePrice;

    @TableField("wholesale_price")
    private BigDecimal wholesalePrice;

    @TableField("tax_rate")
    private BigDecimal taxRate;

    @TableField("amount")
    private BigDecimal amount;

    @TableField("remark")
    private String remark;

    @TableField("sort_order")
    private Integer sortOrder;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
