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
 * 年度总计划实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_annual")
public class PlanAnnual implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("plan_no")
    private String planNo;

    @TableField("plan_name")
    private String planName;

    @TableField("plan_year")
    private Integer planYear;

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("plan_status")
    private String planStatus;

    @TableField("target_start_date")
    private LocalDate targetStartDate;

    @TableField("target_end_date")
    private LocalDate targetEndDate;

    @TableField("total_income_target")
    private BigDecimal totalIncomeTarget;

    @TableField("noi_target")
    private BigDecimal noiTarget;

    @TableField("overall_lease_rate_target")
    private BigDecimal overallLeaseRateTarget;

    @TableField("overall_efficiency_target")
    private BigDecimal overallEfficiencyTarget;

    @TableField("budget_total")
    private BigDecimal budgetTotal;

    @TableField("description")
    private String description;

    @TableField("prepared_by")
    private String preparedBy;

    @TableField("approved_by")
    private String approvedBy;

    @TableField("approval_date")
    private LocalDateTime approvalDate;

    @TableField("approval_comments")
    private String approvalComments;

    @TableField("wf_instance_id")
    private Long wfInstanceId;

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
