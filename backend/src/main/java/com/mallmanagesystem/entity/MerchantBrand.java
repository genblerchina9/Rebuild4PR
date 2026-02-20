package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 品牌实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_brand")
public class MerchantBrand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 品牌ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 品牌名称
     */
    @TableField("brand_name")
    private String brandName;

    /**
     * 品牌编码
     */
    @TableField("brand_code")
    private String brandCode;

    /**
     * 品牌logo
     */
    @TableField("brand_logo")
    private String brandLogo;

    /**
     * 品牌等级（INTERNATIONAL国际品牌 NATIONAL国内品牌 ORDINARY普通品牌）
     */
    @TableField("brand_level")
    private String brandLevel;

    /**
     * 行业ID
     */
    @TableField("industry_id")
    private Long industryId;

    /**
     * 品牌介绍
     */
    @TableField("brand_description")
    private String brandDescription;

    /**
     * 总部地址
     */
    @TableField("headquarters")
    private String headquarters;

    /**
     * 创立年份
     */
    @TableField("founding_year")
    private Integer foundingYear;

    /**
     * 联系人
     */
    @TableField("contact_person")
    private String contactPerson;

    /**
     * 联系电话
     */
    @TableField("contact_phone")
    private String contactPhone;

    /**
     * 联系邮箱
     */
    @TableField("contact_email")
    private String contactEmail;

    /**
     * 官网地址
     */
    @TableField("website")
    private String website;

    /**
     * 合作案例
     */
    @TableField("cooperation_cases")
    private String cooperationCases;

    /**
     * 品牌类型（ANCHOR主力店 SUB_ANCHOR次主力 STANDARD散铺）
     */
    @TableField("brand_type")
    private String brandType;

    /**
     * 最小面积需求（㎡）
     */
    @TableField("min_area")
    private BigDecimal minArea;

    /**
     * 最大面积需求（㎡）
     */
    @TableField("max_area")
    private BigDecimal maxArea;

    /**
     * 是否需要排烟（0否 1是）
     */
    @TableField("need_exhaust")
    private Integer needExhaust;

    /**
     * 是否需要独立电表（0否 1是）
     */
    @TableField("need_power")
    private Integer needPower;

    /**
     * 电量需求说明
     */
    @TableField("power_demand")
    private String powerDemand;

    /**
     * 租金承受力上限（元/㎡/月）
     */
    @TableField("rent_tolerance")
    private BigDecimal rentTolerance;

    /**
     * 是否首选品牌（0否 1是）
     */
    @TableField("is_preferred")
    private Integer isPreferred;

    /**
     * 是否备选品牌（0否 1是）
     */
    @TableField("is_alternative")
    private Integer isAlternative;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常（兼容旧逻辑）
     */
    @TableField("status")
    private Integer status;

    /**
     * 审核状态：PENDING待审核 APPROVED已通过 REJECTED已驳回
     */
    @TableField("approval_status")
    private String approvalStatus;

    /**
     * 合作状态：AVAILABLE可合作 INTENTION意向中 COOPERATING合作中 SUSPENDED暂停合作 BLACKLISTED黑名单
     */
    @TableField("cooperation_status")
    private String cooperationStatus;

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
