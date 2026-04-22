package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 计划复盘记录实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("plan_review")
public class PlanReview implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("annual_plan_id")
    private Long annualPlanId;

    @TableField("quarterly_plan_id")
    private Long quarterlyPlanId;

    @TableField("review_type")
    private String reviewType;

    @TableField("review_period")
    private String reviewPeriod;

    @TableField("review_date")
    private LocalDate reviewDate;

    @TableField("participants")
    private String participants;

    @TableField("summary")
    private String summary;

    @TableField("issues")
    private String issues;

    @TableField("lessons")
    private String lessons;

    @TableField("action_items")
    private String actionItems;

    @TableField("score")
    private BigDecimal score;

    @TableField("review_status")
    private String reviewStatus;

    @TableField("prepared_by")
    private String preparedBy;

    @TableField("sort_order")
    private Integer sortOrder;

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
