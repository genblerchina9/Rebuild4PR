package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 意向管理实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_intention")
public class MerchantIntention implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 意向ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 意向书编号
     */
    @TableField("intention_no")
    private String intentionNo;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 资产ID
     */
    @TableField("asset_id")
    private Long assetId;

    /**
     * 资产类型
     */
    @TableField("asset_type")
    private String assetType;

    /**
     * 品牌ID
     */
    @TableField("brand_id")
    private Long brandId;

    /**
     * 业态ID（实际落位业态）
     */
    @TableField("business_type_id")
    private Long businessTypeId;

    /**
     * 签约公司
     */
    @TableField("sign_company")
    private String signCompany;

    /**
     * 意向日期
     */
    @TableField("intention_date")
    private LocalDate intentionDate;

    /**
     * 拟议租金
     */
    @TableField("proposed_rent")
    private BigDecimal proposedRent;

    /**
     * 拟议面积
     */
    @TableField("proposed_area")
    private BigDecimal proposedArea;

    /**
     * 拟议开始日期
     */
    @TableField("proposed_start_date")
    private LocalDate proposedStartDate;

    /**
     * 拟议结束日期
     */
    @TableField("proposed_end_date")
    private LocalDate proposedEndDate;

    /**
     * 免租期
     */
    @TableField("rent_free_period")
    private Integer rentFreePeriod;

    /**
     * 保证金金额
     */
    @TableField("deposit_amount")
    private BigDecimal depositAmount;

    /**
     * 付款方式
     */
    @TableField("payment_method")
    private String paymentMethod;

    /**
     * 计租方式(FIXED/COMMISSION/GUARANTEED_HIGHER)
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
     * 物业费
     */
    @TableField("management_fee")
    private BigDecimal managementFee;

    /**
     * 年递增率%
     */
    @TableField("annual_increase_rate")
    private BigDecimal annualIncreaseRate;

    /**
     * 意向金状态(UNPAID/PAID/REFUNDED)
     */
    @TableField("intention_deposit_status")
    private String intentionDepositStatus;

    /**
     * 已缴意向金
     */
    @TableField("deposit_paid_amount")
    private BigDecimal depositPaidAmount;

    /**
     * 经营计划
     */
    @TableField("business_plan")
    private String businessPlan;

    /**
     * 特殊要求
     */
    @TableField("special_requirements")
    private String specialRequirements;

    /**
     * 意向状态（ACTIVE有效 EXPIRED已过期 CANCELLED已取消 CONVERTED已转合同）
     */
    @TableField("intention_status")
    private String intentionStatus;

    /**
     * 意向有效期
     */
    @TableField("expiry_date")
    private LocalDate expiryDate;

    /**
     * 转合同ID
     */
    @TableField("contract_id")
    private Long contractId;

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
