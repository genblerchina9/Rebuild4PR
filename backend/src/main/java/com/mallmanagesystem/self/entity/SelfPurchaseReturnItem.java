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
@TableName("self_purchase_return_item")
public class SelfPurchaseReturnItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("return_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long returnId;

    @TableField("inbound_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundItemId;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("sku_code")
    private String skuCode;

    @TableField("sku_barcode")
    private String skuBarcode;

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

    @TableField("batch_no")
    private String batchNo;

    @TableField("inbound_date")
    private String inboundDate;

    @TableField("dept_name")
    private String deptName;

    @TableField("warehouse_name")
    private String warehouseName;
}
