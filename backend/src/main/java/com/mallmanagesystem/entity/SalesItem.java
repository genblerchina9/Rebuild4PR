package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 销售商品明细（对齐 pos_app.order_items）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sales_item")
public class SalesItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 关联 sales_record.id */
    @TableField("report_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long reportId;

    /** 关联 merchant_product.id */
    @TableField("product_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    /** 关联 merchant_product_sku.id */
    @TableField("sku_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    /** 商品名称（冗余快照） */
    @TableField("product_name")
    private String productName;

    /** SKU编码（冗余快照，对齐POS product_code） */
    @TableField("sku_code")
    private String skuCode;

    /** 单价 */
    @TableField("unit_price")
    private BigDecimal unitPrice;

    /** 数量 */
    @TableField("quantity")
    private Integer quantity;

    /** 折扣率（100=原价，85=85折） */
    @TableField("discount_rate")
    private BigDecimal discountRate;

    /** 折扣金额 */
    @TableField("discount_amount")
    private BigDecimal discountAmount;

    /** 小计 */
    @TableField("subtotal")
    private BigDecimal subtotal;

    /** 营业员ID（预留） */
    @TableField("salesperson_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long salespersonId;

    /** 销售类型: DINE_IN/TAKEOUT/GROUP_BUY/DELIVERY/ONLINE/OFFLINE/OTHER */
    @TableField("sales_type")
    private String salesType;

    /** 行号 */
    @TableField("row_no")
    private Integer rowNo;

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

    /** 仓库ID(自营) */
    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    /** 单位成本(自营) */
    @TableField("cost_amount")
    private BigDecimal costAmount;

    /** 行成本合计(自营) */
    @TableField("total_cost")
    private BigDecimal totalCost;

    /** 核算方式:FIFO/WA(自营) */
    @TableField("costing_method_used")
    private String costingMethodUsed;

    /** 出库批次号(自营) */
    @TableField("batch_no")
    private String batchNo;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
