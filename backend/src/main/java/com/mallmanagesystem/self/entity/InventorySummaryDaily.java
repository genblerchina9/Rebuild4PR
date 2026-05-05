package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("inventory_summary_daily")
public class InventorySummaryDaily implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    @TableField("warehouse_name")
    private String warehouseName;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("sku_code")
    private String skuCode;

    @TableField("product_name")
    private String productName;

    @TableField("snapshot_date")
    private LocalDate snapshotDate;

    @TableField("opening_qty")
    private Integer openingQty;

    @TableField("opening_cost")
    private BigDecimal openingCost;

    @TableField("inbound_qty")
    private Integer inboundQty;

    @TableField("inbound_cost")
    private BigDecimal inboundCost;

    @TableField("outbound_qty")
    private Integer outboundQty;

    @TableField("outbound_cost")
    private BigDecimal outboundCost;

    @TableField("adjust_qty")
    private Integer adjustQty;

    @TableField("adjust_cost")
    private BigDecimal adjustCost;

    @TableField("closing_qty")
    private Integer closingQty;

    @TableField("closing_cost")
    private BigDecimal closingCost;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;
}
