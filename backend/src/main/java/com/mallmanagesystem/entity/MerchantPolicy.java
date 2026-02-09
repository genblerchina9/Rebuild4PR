package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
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
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 项目/门店ID
     */
    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 年度
     */
    @TableField("`year`")
    private Integer year;

    /**
     * 政策层级：0=大政策(基准) 1=资源政策
     */
    @TableField("policy_level")
    private Integer policyLevel;

    /**
     * 所属大政策ID
     */
    @TableField("parent_policy_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentPolicyId;

    /**
     * 绑定具体资源ID
     */
    @TableField("asset_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;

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
    @JsonSerialize(using = ToStringSerializer.class)
    private Long businessTypeId;

    /**
     * 资源类型ID（关联base_asset_type）
     */
    @TableField("asset_type_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetTypeId;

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
     * 计租方式（FIXED固定/COMMISSION扣点/GUARANTEED_HIGHER保底取高/FIXED_PLUS_EXCESS固定+超额）
     */
    @TableField("rent_calculation")
    private String rentCalculation;

    /**
     * 扣点比例%
     */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /**
     * 保底金额
     */
    @TableField("guaranteed_amount")
    private BigDecimal guaranteedAmount;

    /**
     * 超额起算额
     */
    @TableField("excess_threshold")
    private BigDecimal excessThreshold;

    /**
     * 年递增率%
     */
    @TableField("annual_increase_rate")
    private BigDecimal annualIncreaseRate;

    /**
     * 递增周期(年)
     */
    @TableField("increase_cycle")
    private Integer increaseCycle;

    /**
     * 最短合同年限
     */
    @TableField("min_lease_years")
    private Integer minLeaseYears;

    /**
     * 最长合同年限
     */
    @TableField("max_lease_years")
    private Integer maxLeaseYears;

    /**
     * 经营免租期(月)
     */
    @TableField("operation_free_period")
    private Integer operationFreePeriod;

    /**
     * 装修补贴
     */
    @TableField("decoration_subsidy")
    private BigDecimal decorationSubsidy;

    /**
     * 推广基金
     */
    @TableField("promotion_fund")
    private BigDecimal promotionFund;

    /**
     * 楼层系数
     */
    @TableField("floor_coefficient")
    private BigDecimal floorCoefficient;

    /**
     * 位置系数
     */
    @TableField("position_coefficient")
    private BigDecimal positionCoefficient;

    /**
     * 计租面积类型（BUILDING建筑面积/USABLE使用面积）
     */
    @TableField("rent_area_type")
    private String rentAreaType;

    /**
     * 品牌等级要求
     */
    @TableField("brand_level_requirement")
    private String brandLevelRequirement;

    /**
     * 最低营业额
     */
    @TableField("min_turnover")
    private BigDecimal minTurnover;

    /**
     * 最低坪效
     */
    @TableField("min_efficiency")
    private BigDecimal minEfficiency;

    /**
     * 排他条款
     */
    @TableField("exclusivity_clause")
    private String exclusivityClause;

    /**
     * 经营时间
     */
    @TableField("operation_hours")
    private String operationHours;

    /**
     * 计费周期（DAY天/WEEK周/MONTH月/YEAR年/SESSION场次）
     */
    @TableField("billing_cycle")
    private String billingCycle;

    /**
     * 最短租期(天)
     */
    @TableField("min_rental_period")
    private Integer minRentalPeriod;

    /**
     * 最长租期(天)
     */
    @TableField("max_rental_period")
    private Integer maxRentalPeriod;

    /**
     * 扩展属性JSON
     */
    @TableField("ext_attributes")
    private String extAttributes;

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

    /**
     * 资源类型名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String assetTypeName;

    /**
     * 项目名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String orgName;

    /**
     * 业态名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String businessTypeName;

    /**
     * 资源信息：编号+名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String assetInfo;

    /**
     * 所属大政策名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String parentPolicyName;

    /**
     * 资源面积（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private BigDecimal assetArea;

    /**
     * 楼层名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String assetFloorName;

    /**
     * 楼栋名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String assetBuildingName;

    /**
     * 铺位类型（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String assetShopType;

    /**
     * 铺位状态（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String assetStatus;
}
