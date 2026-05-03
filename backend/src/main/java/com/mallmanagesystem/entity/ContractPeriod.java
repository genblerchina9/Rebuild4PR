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
import java.util.List;

/**
 * 合同期限分段实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_period")
public class ContractPeriod implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 分段ID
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
     * 分段序号（1,2,3...）
     */
    @TableField("period_index")
    private Integer periodIndex;

    /**
     * 分段名称（如：第一年度）
     */
    @TableField("period_name")
    private String periodName;

    /**
     * 分段开始日期
     */
    @TableField("start_date")
    private LocalDate startDate;

    /**
     * 分段结束日期
     */
    @TableField("end_date")
    private LocalDate endDate;

    // ========== 递增设置 ==========

    /**
     * 递增类型（NONE-无递增，PERCENT-按比例递增，FIXED-按固定金额递增）
     * 注：此字段用于标识是否启用递增，具体递增方式见 increaseMethod
     */
    @TableField("increase_type")
    private String increaseType;

    /**
     * 递增方式（PERCENT-固定比例，FIXED-固定金额）
     */
    @TableField("increase_method")
    private String increaseMethod;

    /**
     * 递增值（比例%或金额元）
     */
    @TableField("increase_value")
    private BigDecimal increaseValue;

    /**
     * 基于哪个分段递增（NULL表示基于上一段）
     */
    @TableField("base_period_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long basePeriodId;

    // ========== 租金设置 ==========

    /**
     * 租金计算类型（FIXED-固定，COMMISSION-扣点，FIXED_COMMISSION-固定+扣点，GUARANTEED_HIGHER-保底取高）
     */
    @TableField("rent_calc_type")
    private String rentCalcType;

    /**
     * 租金标准（单价）
     */
    @TableField("rent_standard")
    private BigDecimal rentStandard;

    /**
     * 租金单位（YEAR/MONTH/DAY/SQM_MONTH/SQM_DAY）
     */
    @TableField("rent_unit")
    private String rentUnit;

    /**
     * 扣点比例%
     */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /**
     * 扣率计算方式（TIERED-阶梯分段，FLAT-打通全部）
     */
    @TableField("commission_calc_type")
    private String commissionCalcType;

    /**
     * 保底金额
     */
    @TableField("guaranteed_amount")
    private BigDecimal guaranteedAmount;

    // ========== 付款设置 ==========

    /**
     * 付款方式ID（关联base_payment_method）
     */
    @TableField("payment_method_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paymentMethodId;

    /**
     * 付款周期（MONTHLY/QUARTERLY/SEMI_ANNUAL/YEARLY）
     */
    @TableField("payment_cycle")
    private String paymentCycle;

    /**
     * 出单时机（PREPAID-提前，CURRENT-当期）
     */
    @TableField("bill_generate_type")
    private String billGenerateType;

    /**
     * 出单月份（周期内第几个月）
     */
    @TableField("bill_generate_month")
    private Integer billGenerateMonth;

    /**
     * 出单日期（几号）
     */
    @TableField("bill_generate_day")
    private Integer billGenerateDay;

    /**
     * 付款期限（出单后几天）
     */
    @TableField("payment_due_days")
    private Integer paymentDueDays;

    /**
     * 付款截止类型（DAYS_AFTER-指定天数，SPECIFIC_DAY-指定日期）
     */
    @TableField("due_date_type")
    private String dueDateType;

    /**
     * 付款截止日期（1-31），当dueDateType=SPECIFIC_DAY时有效
     */
    @TableField("due_date")
    private Integer dueDate;

    /**
     * 是否启用滞纳金
     */
    @TableField("late_fee_enabled")
    private Integer lateFeeEnabled;

    /**
     * 滞纳金类型（FIXED/PERCENT_DAILY/PERCENT_ONCE）
     */
    @TableField("late_fee_type")
    private String lateFeeType;

    /**
     * 滞纳金值
     */
    @TableField("late_fee_value")
    private BigDecimal lateFeeValue;

    /**
     * 滞纳金上限
     */
    @TableField("late_fee_cap")
    private BigDecimal lateFeeCap;

    /**
     * 宽限期（天）
     */
    @TableField("grace_days")
    private Integer graceDays;

    // ========== 状态 ==========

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

    // ========== 非数据库字段 ==========

    /**
     * 阶梯扣率列表
     */
    @TableField(exist = false)
    private List<ContractPeriodCommission> commissionTiers;

    /**
     * 费用项列表
     */
    @TableField(exist = false)
    private List<ContractFeeItem> feeItems;

    /**
     * 免租段列表
     */
    @TableField(exist = false)
    private List<ContractFreePeriod> freePeriods;
}
