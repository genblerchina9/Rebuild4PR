package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 目标调整记录实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_adjustment")
public class PlanAdjustment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("annual_plan_id")
    private Long annualPlanId;

    @TableField("dept_target_id")
    private Long deptTargetId;

    @TableField("adjustment_no")
    private String adjustmentNo;

    @TableField("original_value")
    private BigDecimal originalValue;

    @TableField("proposed_value")
    private BigDecimal proposedValue;

    @TableField("adjustment_reason")
    private String adjustmentReason;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField("adjustment_status")
    private String adjustmentStatus;

    @TableField("approved_by")
    private String approvedBy;

    @TableField("approval_date")
    private LocalDateTime approvalDate;

    @TableField("approval_comments")
    private String approvalComments;

    @TableField("wf_instance_id")
    private Long wfInstanceId;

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
