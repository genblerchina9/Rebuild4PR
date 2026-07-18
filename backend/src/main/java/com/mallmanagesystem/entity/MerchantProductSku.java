package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品SKU拆码实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_product_sku")
public class MerchantProductSku implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 关联商品ID */
    @TableField("product_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    /** SKU编码 */
    @TableField("sku_code")
    private String skuCode;

    /** SKU名称 */
    @TableField("sku_name")
    private String skuName;

    /** SKU条码 */
    @TableField("sku_barcode")
    private String skuBarcode;

    /** PLU码 */
    @TableField("plu_code")
    private String pluCode;

    /** 维度1名称 */
    @TableField("dim1_name")
    private String dim1Name;

    /** 维度1值 */
    @TableField("dim1_value")
    private String dim1Value;

    /** 维度2名称 */
    @TableField("dim2_name")
    private String dim2Name;

    /** 维度2值 */
    @TableField("dim2_value")
    private String dim2Value;

    /** 是否默认(1=是) */
    @TableField("is_default")
    private Integer isDefault;

    /** 销售上报(1=是) */
    @TableField("is_sales_report")
    private Integer isSalesReport;

    /** 库存管理(1=是) */
    @TableField("is_inventory_manage")
    private Integer isInventoryManage;

    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    /** 状态(1=启用) */
    @TableField("status")
    private Integer status;

    /** SKU 级核算方式覆盖：FIFO/WA（NULL 继承 product 级） */
    @TableField("costing_method")
    private String costingMethod;

    /** SKU 级税率覆盖（NULL 继承 product 级） */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 零售价 */
    @TableField("retail_price")
    private BigDecimal retailPrice;

    /** 成本价/采购价 */
    @TableField("cost_price")
    private BigDecimal costPrice;

    /** 批发价 */
    @TableField("wholesale_price")
    private BigDecimal wholesalePrice;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
