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
@TableName("bill")
public class Bill implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充当前登录组织）
     */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 合同ID
     */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /**
     * 关联装修筹备ID（费用来源为RENOVATION时）
     */
    @TableField("renovation_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long renovationId;

    /**
     * 费用来源: CONTRACT-合同生成, MANUAL-手动录入, RENOVATION-装修费用
     */
    @TableField("fee_source")
    private String feeSource;

    /**
     * 费用类型: NORMAL-正常, ADJUST-调整, REDUCE-减免, SUPPLEMENT-补录
     */
    @TableField("fee_type")
    private String feeType;

    /**
     * 账单方向：RECEIVABLE 应收 / PAYABLE 应付。老数据默认 RECEIVABLE。
     */
    @TableField("direction")
    private String direction;

    /**
     * 账单来源：LEASE_FEE / JOINT_SETTLEMENT / SELF_PURCHASE / UNIFIED_CASHIER / OTHER。
     * 老数据默认 LEASE_FEE。
     */
    @TableField("bill_source")
    private String billSource;

    /**
     * 对手方ID（统一 merchant_info.id；联营=商户 / 自营=供应商）。
     */
    @TableField("partner_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;

    /**
     * 业务管理部门ID（双线管理-业务线）。
     */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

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
     * 收费主体ID
     */
    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    /**
     * 收费主体名称
     */
    @TableField("sign_company_name")
    private String signCompanyName;

    /**
     * 计费方式
     */
    @TableField("calc_type")
    private String calcType;

    /**
     * 租金计算类型(FIXED/COMMISSION/FIXED_COMMISSION/GUARANTEED_HIGHER)
     */
    @TableField("rent_calc_type")
    private String rentCalcType;

    /**
     * 当月已审核销售额
     */
    @TableField("sales_amount")
    private BigDecimal salesAmount;

    /**
     * 扣点金额
     */
    @TableField("commission_amount")
    private BigDecimal commissionAmount;

    /**
     * 固定租金部分
     */
    @TableField("fixed_rent_amount")
    private BigDecimal fixedRentAmount;

    /**
     * 保底金额
     */
    @TableField("guaranteed_amount")
    private BigDecimal guaranteedAmount;

    /**
     * 扣点是否已结算(0待销售数据 1已结算)
     */
    @TableField("commission_settled")
    private Integer commissionSettled;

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
     * 税率（0.13 表示 13%）。NULL 视为 0（不含税）。
     */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;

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
     * 状态(DRAFT/CONFIRMED/PENDING/PARTIAL/PAID/OVERDUE)
     */
    @TableField("status")
    private String status;

    /**
     * 是否可退还(0否1是)
     */
    @TableField("is_refundable")
    private Integer isRefundable;

    /**
     * 退还状态(NONE/PENDING_REFUND/REFUNDED)
     */
    @TableField("refund_status")
    private String refundStatus;

    /**
     * 退还金额
     */
    @TableField("refund_amount")
    private BigDecimal refundAmount;

    /**
     * 退还时间
     */
    @TableField("refund_time")
    private LocalDateTime refundTime;

    /**
     * 退还备注
     */
    @TableField("refund_remark")
    private String refundRemark;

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

    // ========== 关联费用项目信息（非DB字段，接口enrichment用）==========
    /** 开票商品名称（来自 base_fee_item） */
    @TableField(exist = false)
    private String invoiceGoodsName;

    /** 税率（来自 base_fee_item） */
    @TableField(exist = false)
    private java.math.BigDecimal taxRate;

    /** 费用编码（来自 base_fee_item.item_code） */
    @TableField(exist = false)
    private String feeItemCode;

    /** 合同计费标准描述（如"65.00元/㎡/月"、"300.00元/月"） */
    @TableField(exist = false)
    private String calcDesc;
}
