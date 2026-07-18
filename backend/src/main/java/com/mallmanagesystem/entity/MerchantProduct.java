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
 * 商品主数据实体类（自然属性）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_product")
public class MerchantProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 商品编码 */
    @TableField("product_code")
    private String productCode;

    /** 商品名称 */
    @TableField("product_name")
    private String productName;

    /** 商品全称 */
    @TableField("full_name")
    private String fullName;

    /** 拼音码 */
    @TableField("pinyin_code")
    private String pinyinCode;

    /** 关联品牌ID */
    @TableField("brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    /** 品类ID */
    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    /** 条形码/国际码 */
    @TableField("barcode")
    private String barcode;

    /** 条码类型 */
    @TableField("barcode_type")
    private String barcodeType;

    /** SKU编码 */
    @TableField("sku")
    private String sku;

    /** 规格型号 */
    @TableField("specification")
    private String specification;

    /** 产地 */
    @TableField("origin")
    private String origin;

    /** 季节 */
    @TableField("season")
    private String season;

    /** 保质期(天) */
    @TableField("shelf_life_days")
    private Integer shelfLifeDays;

    /** 净重(kg) */
    @TableField("weight")
    private BigDecimal weight;

    /** 商品花色 */
    @TableField("color_pattern")
    private String colorPattern;

    /** 质量等级 */
    @TableField("quality_grade")
    private String qualityGrade;

    /** 质地含量 */
    @TableField("texture_content")
    private String textureContent;

    /** 计量单位 */
    @TableField("unit")
    private String unit;

    /** 商品图片 */
    @TableField("image_url")
    private String imageUrl;

    /** 商品类型（SINGLE/CATEGORY） */
    @TableField("product_type")
    private String productType;

    /** 状态（1=启用, 0=停用） */
    @TableField("status")
    private Integer status;

    /** 审核状态：DRAFT=草稿 APPROVED=已审核 */
    @TableField("approval_status")
    private String approvalStatus;

    /** 审核人 */
    @TableField("approve_by")
    private String approveBy;

    /** 审核时间 */
    @TableField("approve_time")
    private java.time.LocalDateTime approveTime;

    /** 备注 */
    @TableField("remark")
    private String remark;

    // ========== 税务信息 ==========
    @TableField("customs_tax_rate")
    private BigDecimal customsTaxRate;

    @TableField("consumption_tax_rate")
    private BigDecimal consumptionTaxRate;

    @TableField("input_tax_rate")
    private BigDecimal inputTaxRate;

    @TableField("output_tax_rate")
    private BigDecimal outputTaxRate;

    @TableField("tax_category")
    private String taxCategory;

    // ========== 标记位 ==========
    @TableField("is_bulk")
    private Integer isBulk;

    @TableField("is_special_sale")
    private Integer isSpecialSale;

    @TableField("allow_decimal_qty")
    private Integer allowDecimalQty;

    @TableField("is_fresh")
    private Integer isFresh;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;

    // ========== 废弃字段（兼容过渡，暂不删除） ==========

    /** @deprecated 已迁移到 merchant_product_contract 表 */
    @Deprecated
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** @deprecated 已迁移到 merchant_product_contract 表 */
    @Deprecated
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** @deprecated 已迁移到 merchant_product_contract 表 */
    @Deprecated
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /** @deprecated 已迁移到 merchant_product_contract 表 */
    @Deprecated
    @TableField("is_default")
    private Integer isDefault;

    // ========== 非数据库字段 ==========

    /** 品类名称 */
    @TableField(exist = false)
    private String categoryName;

    /** 品牌名称 */
    @TableField(exist = false)
    private String brandName;

    /** 绑定合同数 */
    @TableField(exist = false)
    private Integer bindingCount;


    /** SKU数（用于列表展示） */
    @TableField(exist = false)
    private Integer skuCount;

    /** 业务模式：JOINT 联营 / SELF_OP 自营 / LEASE_UNIFIED 租赁统一收银。老数据默认 JOINT。 */
    @TableField("business_mode")
    private String businessMode;

    /** 商品归属管理部门ID（双线管理-业务线） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 默认参考进价（merchant_product 自身字段；自营场景必填） */
    @TableField("purchase_price")
    private BigDecimal defaultPurchasePrice;

    /** 默认标准零售价（merchant_product 自身字段；自营场景必填） */
    @TableField("retail_price")
    private BigDecimal defaultRetailPrice;

    /** 是否管理库存：0 否 / 1 是。自营=1，联营=0。 */
    @TableField("manage_inventory")
    private Integer manageInventory;

    /** 核算方式：FIFO 先进先出 / WA 加权移动平均（自营必填，联营 NULL） */
    @TableField("costing_method")
    private String costingMethod;

    /** 默认绑定记录ID */
    @TableField(exist = false)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long bindingId;

    /** 零售价（来自绑定表 / SKU 联接，运行时注入） */
    @TableField(exist = false)
    private BigDecimal retailPrice;

    /** 采购价（来自绑定表 / SKU 联接，运行时注入） */
    @TableField(exist = false)
    private BigDecimal purchasePrice;

    /** 结算方式（来自绑定表） */
    @TableField(exist = false)
    private String settlementMethod;

    /** 商户名称 */
    @TableField(exist = false)
    private String merchantName;

    /** 合同编号 */
    @TableField(exist = false)
    private String contractNo;

    /** 业务状态 */
    @TableField(exist = false)
    private String businessStatus;
}
