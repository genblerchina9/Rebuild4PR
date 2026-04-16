package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 付款方式基础实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("base_payment_method")
public class BasePaymentMethod implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 付款方式ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 编码
     */
    @TableField("method_code")
    private String methodCode;

    /**
     * 名称
     */
    @TableField("method_name")
    private String methodName;

    /**
     * 周期天数
     */
    @TableField("cycle_days")
    private Integer cycleDays;

    /**
     * 周期类型（MONTHLY-按月，QUARTERLY-按季，HALF_YEARLY-半年，YEARLY-按年，ONE_TIME-一次性）
     */
    @TableField("cycle_type")
    private String cycleType;

    /**
     * 默认出单时机（ADVANCE-提前出单，CURRENT-当期出单，ARREARS-次期出单）
     */
    @TableField("default_bill_type")
    private String defaultBillType;

    /**
     * 默认出单日期（1-31）
     */
    @TableField("default_bill_day")
    private Integer defaultBillDay;

    /**
     * 默认付款期限（天数）
     */
    @TableField("default_due_days")
    private Integer defaultDueDays;

    /**
     * 付款周期单位：MONTHS-按月计算，DAYS-按固定天数
     */
    @TableField("cycle_unit")
    private String cycleUnit;

    /**
     * 付款截止类型：SPECIFIC_DAY-指定日期，DAYS_AFTER-指定天数
     */
    @TableField("due_date_type")
    private String dueDateType;

    /**
     * 付款截止日期（1-31），当due_date_type=SPECIFIC_DAY时有效
     */
    @TableField("due_date")
    private Integer dueDate;

    /**
     * 是否启用滞纳金（0否 1是）
     */
    @TableField("late_fee_enabled")
    private Integer lateFeeEnabled;

    /**
     * 滞纳金类型（FIXED-固定金额，PERCENT-按比例）
     */
    @TableField("late_fee_type")
    private String lateFeeType;

    /**
     * 滞纳金数值
     */
    @TableField("late_fee_value")
    private BigDecimal lateFeeValue;

    /**
     * 宽限天数
     */
    @TableField("grace_days")
    private Integer graceDays;

    /**
     * 是否系统内置（0否 1是）
     */
    @TableField("is_system")
    private Integer isSystem;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态（0停用 1正常）
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志（0未删除 1已删除）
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
