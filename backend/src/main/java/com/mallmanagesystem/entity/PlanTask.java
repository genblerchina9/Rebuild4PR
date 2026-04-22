package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 执行任务实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_task")
public class PlanTask implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("annual_plan_id")
    private Long annualPlanId;

    @TableField("quarterly_plan_id")
    private Long quarterlyPlanId;

    @TableField("dept_target_id")
    private Long deptTargetId;

    @TableField("task_no")
    private String taskNo;

    @TableField("task_name")
    private String taskName;

    @TableField("department")
    private String department;

    @TableField("task_type")
    private String taskType;

    @TableField("target_value")
    private BigDecimal targetValue;

    @TableField("actual_value")
    private BigDecimal actualValue;

    @TableField("achievement_rate")
    private BigDecimal achievementRate;

    @TableField("deadline")
    private LocalDate deadline;

    @TableField("assigned_to")
    private String assignedTo;

    @TableField("assigned_dept_id")
    private Long assignedDeptId;

    @TableField("priority")
    private String priority;

    @TableField("task_status")
    private String taskStatus;

    @TableField("progress")
    private Integer progress;

    @TableField("description")
    private String description;

    @TableField("completion_date")
    private LocalDateTime completionDate;

    @TableField("actual_results")
    private String actualResults;

    @TableField("parent_task_id")
    private Long parentTaskId;

    @TableField("sort_order")
    private Integer sortOrder;

    @TableField("status")
    private Integer status;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField("remark")
    private String remark;
}
