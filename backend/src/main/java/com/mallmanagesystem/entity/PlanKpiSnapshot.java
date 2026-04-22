package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * KPI实际值快照实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_kpi_snapshot")
public class PlanKpiSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("annual_plan_id")
    private Long annualPlanId;

    @TableField("dept_target_id")
    private Long deptTargetId;

    @TableField("snapshot_date")
    private LocalDate snapshotDate;

    @TableField("snapshot_type")
    private String snapshotType;

    @TableField("period_label")
    private String periodLabel;

    @TableField("target_value")
    private BigDecimal targetValue;

    @TableField("actual_value")
    private BigDecimal actualValue;

    @TableField("achievement_rate")
    private BigDecimal achievementRate;

    @TableField("yoy_value")
    private BigDecimal yoyValue;

    @TableField("calc_method")
    private String calcMethod;

    @TableField("calc_detail")
    private String calcDetail;

    @TableField("snapshot_by")
    private String snapshotBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;
}
