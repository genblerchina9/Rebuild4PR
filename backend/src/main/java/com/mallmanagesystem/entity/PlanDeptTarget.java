package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 部门KPI目标实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_dept_target")
public class PlanDeptTarget implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("annual_plan_id")
    private Long annualPlanId;

    @TableField("department")
    private String department;

    @TableField("dept_id")
    private Long deptId;

    @TableField("indicator_id")
    private Long indicatorId;

    @TableField("annual_target")
    private BigDecimal annualTarget;

    @TableField("q1_target")
    private BigDecimal q1Target;

    @TableField("q2_target")
    private BigDecimal q2Target;

    @TableField("q3_target")
    private BigDecimal q3Target;

    @TableField("q4_target")
    private BigDecimal q4Target;

    @TableField("weight")
    private BigDecimal weight;

    @TableField("measurement_rule")
    private String measurementRule;

    @TableField("responsible_person")
    private String responsiblePerson;

    @TableField("target_status")
    private String targetStatus;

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
