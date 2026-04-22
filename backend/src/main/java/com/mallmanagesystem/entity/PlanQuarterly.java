package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 季度执行计划实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_quarterly")
public class PlanQuarterly implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("annual_plan_id")
    private Long annualPlanId;

    @TableField("quarter")
    private Integer quarter;

    @TableField("plan_name")
    private String planName;

    @TableField("year_quarter")
    private String yearQuarter;

    @TableField("start_date")
    private LocalDate startDate;

    @TableField("end_date")
    private LocalDate endDate;

    @TableField("quarter_status")
    private String quarterStatus;

    @TableField("key_tasks")
    private String keyTasks;

    @TableField("key_risks")
    private String keyRisks;

    @TableField("responsible_person")
    private String responsiblePerson;

    @TableField("participants")
    private String participants;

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
