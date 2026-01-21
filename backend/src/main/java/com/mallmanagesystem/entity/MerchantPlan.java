package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 招商计划实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_plan")
public class MerchantPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 计划ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划名称
     */
    @TableField("plan_name")
    private String planName;

    /**
     * 计划类型（ANNUAL年度 QUARTERLY季度 MONTHLY月度）
     */
    @TableField("plan_type")
    private String planType;

    /**
     * 目标开始日期
     */
    @TableField("target_start_date")
    private LocalDate targetStartDate;

    /**
     * 目标结束日期
     */
    @TableField("target_end_date")
    private LocalDate targetEndDate;

    /**
     * 目标出租率
     */
    @TableField("target_rent_rate")
    private BigDecimal targetRentRate;

    /**
     * 目标总收入
     */
    @TableField("target_total_income")
    private BigDecimal targetTotalIncome;

    /**
     * 业态占比目标（JSON格式）
     */
    @TableField("business_type_targets")
    private String businessTypeTargets;

    /**
     * 重点任务
     */
    @TableField("key_tasks")
    private String keyTasks;

    /**
     * 计划描述
     */
    @TableField("plan_description")
    private String planDescription;

    /**
     * 负责人
     */
    @TableField("responsible_person")
    private String responsiblePerson;

    /**
     * 参与人员（JSON格式）
     */
    @TableField("participants")
    private String participants;

    /**
     * 审批状态（DRAFT草稿 PENDING待审批 APPROVED已批准 REJECTED已拒绝）
     */
    @TableField("approval_status")
    private String approvalStatus;

    /**
     * 审批人
     */
    @TableField("approver")
    private String approver;

    /**
     * 审批时间
     */
    @TableField("approval_date")
    private LocalDateTime approvalDate;

    /**
     * 审批意见
     */
    @TableField("approval_comments")
    private String approvalComments;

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
