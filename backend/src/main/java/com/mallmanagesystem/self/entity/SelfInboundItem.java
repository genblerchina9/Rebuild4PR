package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_inbound_item")
public class SelfInboundItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("inbound_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundId;

    @TableField("order_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("sku_code")
    private String skuCode;

    @TableField("sku_name")
    private String skuName;

    @TableField("spec_values")
    private String specValues;

    @TableField("qty")
    private Integer qty;

    @TableField("unit_price")
    private BigDecimal unitPrice;

    @TableField("tax_rate")
    private BigDecimal taxRate;

    @TableField("gross_amount")
    private BigDecimal grossAmount;

    @TableField("tax_amount")
    private BigDecimal taxAmount;

    @TableField("net_amount")
    private BigDecimal netAmount;

    @TableField("batch_no")
    private String batchNo;

    @TableField("sku_barcode")
    private String skuBarcode;

    @TableField("order_qty")
    private Integer orderQty;

    @TableField("order_sub_qty")
    private Integer orderSubQty;

    @TableField("received_sub_qty")
    private Integer receivedSubQty;

    @TableField("tax_inclusive_price")
    private BigDecimal taxInclusivePrice;

    @TableField("tax_exclusive_price")
    private BigDecimal taxExclusivePrice;

    @TableField("retail_price")
    private BigDecimal retailPrice;

    @TableField("purchase_uom")
    private String purchaseUom;

    @TableField("conversion_rate")
    private BigDecimal conversionRate;

    @TableField("is_gift")
    private Integer isGift;

    @TableField("production_date")
    private LocalDate productionDate;

    @TableField("expiry_date")
    private LocalDate expiryDate;
}
