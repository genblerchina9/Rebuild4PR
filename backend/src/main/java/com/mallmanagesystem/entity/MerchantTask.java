package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 招商任务实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_task")
public class MerchantTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 计划ID
     */
    @TableField("plan_id")
    private Long planId;

    /**
     * 任务名称
     */
    @TableField("task_name")
    private String taskName;

    /**
     * 任务类型（RECRUITMENT招商 NEGOTIATION洽谈 SIGNING签约 OTHER其他）
     */
    @TableField("task_type")
    private String taskType;

    /**
     * 目标资产类型
     */
    @TableField("target_asset_type")
    private String targetAssetType;

    /**
     * 目标资产ID
     */
    @TableField("target_asset_id")
    private Long targetAssetId;

    /**
     * 目标商户ID
     */
    @TableField("target_merchant_id")
    private Long targetMerchantId;

    /**
     * 目标商户数量
     */
    @TableField("target_merchant_count")
    private Integer targetMerchantCount;

    /**
     * 目标收入
     */
    @TableField("target_income")
    private BigDecimal targetIncome;

    /**
     * 截止日期
     */
    @TableField("deadline")
    private LocalDate deadline;

    /**
     * 指派人
     */
    @TableField("assigned_to")
    private String assignedTo;

    /**
     * 任务描述
     */
    @TableField("task_description")
    private String taskDescription;

    /**
     * 任务要求
     */
    @TableField("task_requirements")
    private String taskRequirements;

    /**
     * 任务状态（PENDING待开始 IN_PROGRESS进行中 COMPLETED已完成 CANCELLED已取消 OVERDUE已逾期）
     */
    @TableField("task_status")
    private String taskStatus;

    /**
     * 进度百分比
     */
    @TableField("progress")
    private Integer progress;

    /**
     * 完成时间
     */
    @TableField("completion_date")
    private LocalDateTime completionDate;

    /**
     * 实际完成情况
     */
    @TableField("actual_results")
    private String actualResults;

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
