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
 * 合同月度费用分解实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_monthly_fee")
public class ContractMonthlyFee implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 合同ID
     */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /**
     * 费用来源: CONTRACT-合同生成, MANUAL-手动录入
     */
    @TableField("fee_source")
    private String feeSource;

    /**
     * 费用类型: NORMAL-正常, ADJUST-调整, REDUCE-减免, SUPPLEMENT-补录
     */
    @TableField("fee_type")
    private String feeType;

    /**
     * 分段ID
     */
    @TableField("period_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long periodId;

    /**
     * 年月(YYYY-MM)
     */
    @TableField("`year_month`")
    private String yearMonth;

    /**
     * 期数（付款周期序号）
     */
    @TableField("period_num")
    private Integer periodNum;

    /**
     * 关联的应付计划ID
     */
    @TableField("payment_plan_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paymentPlanId;

    /**
     * 出单日
     */
    @TableField("bill_date")
    private LocalDate billDate;

    /**
     * 应付截止日
     */
    @TableField("due_date")
    private LocalDate dueDate;

    /**
     * 费用项目ID
     */
    @TableField("fee_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long feeItemId;

    /**
     * 费用名称
     */
    @TableField("fee_item_name")
    private String feeItemName;

    /**
     * 计费方式
     */
    @TableField("calc_type")
    private String calcType;

    /**
     * 原金额
     */
    @TableField("original_amount")
    private BigDecimal originalAmount;

    /**
     * 折扣率%
     */
    @TableField("discount_rate")
    private BigDecimal discountRate;

    /**
     * 实际金额
     */
    @TableField("actual_amount")
    private BigDecimal actualAmount;

    /**
     * 是否免租期内
     */
    @TableField("is_free")
    private Integer isFree;

    /**
     * 是否应用递增
     */
    @TableField("is_increase_applied")
    private Integer isIncreaseApplied;

    /**
     * 递增比例
     */
    @TableField("increase_rate")
    private BigDecimal increaseRate;

    /**
     * 递增类型(PERCENT/FIXED)
     */
    @TableField("increase_type")
    private String increaseType;

    /**
     * 月度起始日期
     */
    @TableField("month_start_date")
    private LocalDate monthStartDate;

    /**
     * 月度截止日期
     */
    @TableField("month_end_date")
    private LocalDate monthEndDate;

    /**
     * 当月天数
     */
    @TableField("days_in_month")
    private Integer daysInMonth;

    /**
     * 实际计费天数
     */
    @TableField("actual_days")
    private Integer actualDays;

    /**
     * 状态(PENDING/PAID/OVERDUE)
     */
    @TableField("status")
    private String status;

    /**
     * 已付金额
     */
    @TableField("paid_amount")
    private BigDecimal paidAmount;

    /**
     * 付款时间
     */
    @TableField("paid_time")
    private LocalDateTime paidTime;

    /**
     * 删除标志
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

    /**
     * 创建人(手动录入时)
     */
    @TableField("created_by")
    private String createdBy;
}
