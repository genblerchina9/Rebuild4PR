package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_stocktaking_item")
public class SelfStocktakingItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("stocktaking_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long stocktakingId;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("sku_code")
    private String skuCode;

    @TableField("sku_name")
    private String skuName;

    @TableField("spec_values")
    private String specValues;

    @TableField("system_qty")
    private Integer systemQty;

    @TableField("actual_qty")
    private Integer actualQty;

    @TableField("diff_qty")
    private Integer diffQty;

    @TableField("unit_cost")
    private BigDecimal unitCost;

    @TableField("diff_amount")
    private BigDecimal diffAmount;
}
