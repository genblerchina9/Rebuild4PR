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
 * 费用项目基础实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("base_fee_item")
public class BaseFeeItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用项目ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 费用编码
     */
    @TableField("item_code")
    private String itemCode;

    /**
     * 费用名称
     */
    @TableField("item_name")
    private String itemName;

    /**
     * 费用类别（RENTAL-租金类，PROPERTY-物业类，MARKETING-推广类，DEPOSIT-押金类，UTILITY-公用事业类，OTHER-其他）
     */
    @TableField("item_category")
    private String itemCategory;

    /**
     * 计费方式（FIXED-固定金额，PER_AREA-按面积，PERCENT-按比例）
     */
    @TableField("calc_type")
    private String calcType;

    /**
     * 默认值
     */
    @TableField("default_value")
    private BigDecimal defaultValue;

    /**
     * 单位
     */
    @TableField("unit")
    private String unit;

    /**
     * 开票商品名称（发票名目）
     */
    @TableField("invoice_goods_name")
    private String invoiceGoodsName;

    /**
     * 税收分类编码（19位）
     */
    @TableField("tax_classify_code")
    private String taxClassifyCode;

    /**
     * 税收分类编码ID（外键关联）
     */
    @TableField("tax_code_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long taxCodeId;

    /**
     * 税率，如0.09表示9%
     */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 费用属性：COST-记成本/FEE-记费用 */
    @TableField("fee_attribute")
    private String feeAttribute;

    /** 收款方式：DEDUCT-账扣/CASH-现金 */
    @TableField("collection_method")
    private String collectionMethod;

    /**
     * 是否系统内置（0否 1是）
     */
    @TableField("is_system")
    private Integer isSystem;

    /**
     * 是否自动创建到合同（0否 1是）
     */
    @TableField("auto_create")
    private Integer autoCreate;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态（0停用 1正常）
     */
    @TableField("status")
    private Integer status;

    /**
     * 是否可退还(0否1是)
     */
    @TableField("is_refundable")
    private Integer isRefundable;

    /**
     * 删除标志（0未删除 1已删除）
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /**
     * 创建者
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;
}
