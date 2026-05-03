package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 品牌落位实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_placement")
public class MerchantPlacement implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    private Long orgId;

    /**
     * 落位编号
     */
    @TableField("placement_no")
    private String placementNo;

    /**
     * 铺位ID
     */
    @TableField("shop_id")
    private Long shopId;

    /**
     * 品牌ID
     */
    @TableField("brand_id")
    private Long brandId;

    /**
     * 商户ID（可选）
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 落位业态ID
     */
    @TableField("business_type_id")
    private Long businessTypeId;

    /**
     * 落位类型（PRIMARY首选 SECONDARY次选 ALTERNATIVE备选）
     */
    @TableField("placement_type")
    private String placementType;

    /**
     * 优先级
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 拟议租金
     */
    @TableField("proposed_rent")
    private BigDecimal proposedRent;

    /**
     * 计租方式（FIXED固定租金 COMMISSION扣点 GUARANTEED保底）
     */
    @TableField("rent_calculation")
    private String rentCalculation;

    /**
     * 扣点比例
     */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /**
     * 保底金额
     */
    @TableField("guaranteed_amount")
    private BigDecimal guaranteedAmount;

    /**
     * 关联意向ID
     */
    @TableField("intention_id")
    private Long intentionId;

    /**
     * 状态（PLACED已落位 CONVERTED已转意向 CANCELLED已取消）
     */
    @TableField("status")
    private String status;

    /**
     * 是否正式落位（0否 1是）
     */
    @TableField("is_formal")
    private Integer isFormal;

    /**
     * 正式落位编号
     */
    @TableField("formal_placement_no")
    private String formalPlacementNo;

    /**
     * 落位开始日期
     */
    @TableField("start_date")
    private LocalDate startDate;

    /**
     * 工程要求
     */
    @TableField("engineering_requirements")
    private String engineeringRequirements;

    /**
     * 工作流实例ID
     */
    @TableField("workflow_instance_id")
    private String workflowInstanceId;

    /**
     * 工作流状态（DRAFT草稿 IN_PROGRESS进行中 APPROVED已通过 REJECTED已拒绝）
     */
    @TableField("workflow_status")
    private String workflowStatus;

    /**
     * 生效时间
     */
    @TableField("effective_time")
    private LocalDateTime effectiveTime;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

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

    // ========================================
    // 关联对象（不映射到数据库字段）
    // ========================================

    /**
     * 关联的铺位信息
     */
    @TableField(exist = false)
    private AssetShop shop;

    /**
     * 关联的品牌信息
     */
    @TableField(exist = false)
    private MerchantBrand brand;

    /**
     * 关联的业态信息
     */
    @TableField(exist = false)
    private BaseBusinessType businessType;

    /**
     * 关联的商户信息
     */
    @TableField(exist = false)
    private MerchantInfo merchant;

    /**
     * 关联的意向信息
     */
    @TableField(exist = false)
    private MerchantIntention intention;

    /**
     * 该铺位的所有落位品牌列表（包含首选、次选、备选）
     * 仅用于列表展示，不映射到数据库
     */
    @TableField(exist = false)
    private List<MerchantPlacement> allPlacements;
}
