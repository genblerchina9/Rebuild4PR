package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 销售日级快照（每日 T+1 02:00 跑批生成）。
 * 支撑报表层"实时（今日）+ 快照（历史）"双轨查询。
 */
@Data
@TableName("sales_summary_daily")
public class SalesSummaryDaily implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    // ===== 维度 =====
    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("store_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;

    @TableField("sale_date")
    private LocalDate saleDate;

    @TableField("business_mode")
    private String businessMode;

    @TableField("partner_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;

    @TableField("brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    @TableField("floor_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;

    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    // ===== 数量 =====
    @TableField("sales_qty")
    private BigDecimal salesQty;

    @TableField("return_qty")
    private BigDecimal returnQty;

    @TableField("net_qty")
    private BigDecimal netQty;

    // ===== 销售金额（含税/去税/税）=====
    @TableField("sales_gross")
    private BigDecimal salesGross;

    @TableField("sales_net")
    private BigDecimal salesNet;

    @TableField("sales_tax")
    private BigDecimal salesTax;

    @TableField("return_gross")
    private BigDecimal returnGross;

    @TableField("return_net")
    private BigDecimal returnNet;

    @TableField("return_tax")
    private BigDecimal returnTax;

    // ===== 成本（自营有，联营 NULL）=====
    @TableField("cost_gross")
    private BigDecimal costGross;

    @TableField("cost_net")
    private BigDecimal costNet;

    @TableField("cost_tax")
    private BigDecimal costTax;

    // ===== 扣点（联营有，自营 NULL）=====
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    @TableField("commission_amount")
    private BigDecimal commissionAmount;

    // ===== 毛利双口径 =====
    @TableField("gross_profit_gross")
    private BigDecimal grossProfitGross;

    @TableField("gross_profit_net")
    private BigDecimal grossProfitNet;

    // ===== 客单/连带 =====
    @TableField("order_count")
    private Integer orderCount;

    @TableField("customer_count")
    private Integer customerCount;

    @TableField("unit_per_customer")
    private BigDecimal unitPerCustomer;

    // ===== 元数据 =====
    @TableField("created_at")
    private LocalDateTime createdAt;
}
