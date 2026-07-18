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
@TableName("self_purchase_order_item")
public class SelfPurchaseOrderItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("order_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("purchase_uom")
    private String purchaseUom;

    @TableField("conversion_rate")
    private BigDecimal conversionRate;

    @TableField("base_qty")
    private Integer baseQty;

    @TableField("is_gift")
    private Integer isGift;

    @TableField("product_code")
    private String productCode;

    @TableField("retail_price")
    private BigDecimal retailPrice;

    @TableField("sku_code")
    private String skuCode;

    @TableField("sku_name")
    private String skuName;

    @TableField("spec_values")
    private String specValues;

    @TableField("qty")
    private Integer qty;

    @TableField("tax_inclusive_price")
    private BigDecimal taxInclusivePrice;

    @TableField("tax_exclusive_price")
    private BigDecimal taxExclusivePrice;

    @TableField("tax_rate")
    private BigDecimal taxRate;

    @TableField("gross_amount")
    private BigDecimal grossAmount;

    @TableField("tax_amount")
    private BigDecimal taxAmount;

    @TableField("net_amount")
    private BigDecimal netAmount;

    @TableField("received_qty")
    private Integer receivedQty;
}
