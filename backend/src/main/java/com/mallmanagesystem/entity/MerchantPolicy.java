package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 招商政策实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_policy")
public class MerchantPolicy implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 政策ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 政策名称
     */
    @TableField("policy_name")
    private String policyName;

    /**
     * 政策类型（RENT租金 PROMOTION促销 OTHER其他）
     */
    @TableField("policy_type")
    private String policyType;

    /**
     * 业态ID
     */
    @TableField("business_type_id")
    private Long businessTypeId;

    /**
     * 最低租金
     */
    @TableField("min_rent")
    private BigDecimal minRent;

    /**
     * 标准租金
     */
    @TableField("standard_rent")
    private BigDecimal standardRent;

    /**
     * 最高租金
     */
    @TableField("max_rent")
    private BigDecimal maxRent;

    /**
     * 物业费标准
     */
    @TableField("management_fee")
    private BigDecimal managementFee;

    /**
     * 免租期（月）
     */
    @TableField("rent_free_period")
    private Integer rentFreePeriod;

    /**
     * 装修期（月）
     */
    @TableField("decoration_period")
    private Integer decorationPeriod;

    /**
     * 保证金月数
     */
    @TableField("deposit_months")
    private Integer depositMonths;

    /**
     * 付款方式（MONTHLY月付 QUARTERLY季付 YEARLY年付）
     */
    @TableField("payment_method")
    private String paymentMethod;

    /**
     * 首选品牌（JSON格式）
     */
    @TableField("preferred_brands")
    private String preferredBrands;

    /**
     * 备选品牌（JSON格式）
     */
    @TableField("alternative_brands")
    private String alternativeBrands;

    /**
     * 业态布局要求
     */
    @TableField("layout_requirements")
    private String layoutRequirements;

    /**
     * 其他条件
     */
    @TableField("other_conditions")
    private String otherConditions;

    /**
     * 生效日期
     */
    @TableField("effective_date")
    private LocalDate effectiveDate;

    /**
     * 失效日期
     */
    @TableField("expiry_date")
    private LocalDate expiryDate;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志：0未删除 1已删除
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
