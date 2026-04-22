package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * KPI指标定义实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_indicator")
public class PlanIndicator implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("indicator_code")
    private String indicatorCode;

    @TableField("indicator_name")
    private String indicatorName;

    @TableField("indicator_name_en")
    private String indicatorNameEn;

    @TableField("department")
    private String department;

    @TableField("category")
    private String category;

    @TableField("unit")
    private String unit;

    @TableField("calc_mode")
    private String calcMode;

    @TableField("calc_expression")
    private String calcExpression;

    @TableField("data_source")
    private String dataSource;

    @TableField("summary_role")
    private String summaryRole;

    @TableField("sort_order")
    private Integer sortOrder;

    @TableField("status")
    private Integer status;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private java.time.LocalDateTime updateTime;

    @TableField("remark")
    private String remark;
}
