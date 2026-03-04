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

    /** 关联品牌ID */
    @TableField("brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    /** 品类ID（关联 base_business_type） */
    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    /** 条形码/国际码 */
    @TableField("barcode")
    private String barcode;

    /** SKU编码 */
    @TableField("sku")
    private String sku;

    /** 规格型号 */
    @TableField("specification")
    private String specification;

    /** 计量单位 */
    @TableField("unit")
    private String unit;

    /** 商品图片 */
    @TableField("image_url")
    private String imageUrl;

    /** 商品类型（LEASE/JOINT/SELF） */
    @TableField("product_type")
    private String productType;

    /** 状态（1=启用, 0=停用） */
    @TableField("status")
    private Integer status;

    /** 备注 */
    @TableField("remark")
    private String remark;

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

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    // ========== 非数据库字段 ==========

    /** 品类名称 */
    @TableField(exist = false)
    private String categoryName;

    /** 品牌名称 */
    @TableField(exist = false)
    private String brandName;

    /** 绑定合同数（用于列表展示） */
    @TableField(exist = false)
    private Integer bindingCount;

    /** 默认绑定记录ID */
    @TableField(exist = false)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long bindingId;

    /** 零售价（来自绑定表） */
    @TableField(exist = false)
    private BigDecimal retailPrice;

    /** 成本价（来自绑定表） */
    @TableField(exist = false)
    private BigDecimal costPrice;

    /** 结算方式（来自绑定表） */
    @TableField(exist = false)
    private String settlementMethod;

    /** 商户名称（兼容旧逻辑） */
    @TableField(exist = false)
    private String merchantName;

    /** 合同编号（兼容旧逻辑） */
    @TableField(exist = false)
    private String contractNo;

    /** 业务状态（根据绑定合同推导：ACTIVE/PARTIAL/EXPIRED/UNBOUND） */
    @TableField(exist = false)
    private String businessStatus;
}
