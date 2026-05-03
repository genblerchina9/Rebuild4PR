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
 * 应收应付计划实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_payment_plan")
public class ContractPaymentPlan implements Serializable {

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
     * 账单编号
     */
    @TableField("bill_no")
    private String billNo;

    /**
     * 账单来源: CONTRACT-合同生成, MANUAL-手动生成, MIXED-混合
     */
    @TableField("fee_source")
    private String feeSource;

    /**
     * 合同ID
     */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /**
     * 合同编号(冗余)
     */
    @TableField("contract_no")
    private String contractNo;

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
     * 商户名称(冗余)
     */
    @TableField("merchant_name")
    private String merchantName;

    /**
     * 品牌名称(冗余)
     */
    @TableField("brand_name")
    private String brandName;

    /**
     * 铺位名称(冗余)
     */
    @TableField("asset_name")
    private String assetName;

    /**
     * 期数
     */
    @TableField("period_num")
    private Integer periodNum;

    /**
     * 出单日
     */
    @TableField("bill_date")
    private LocalDate billDate;

    /**
     * 计划日期（账单生成日）
     */
    @TableField("plan_date")
    private LocalDate planDate;

    /**
     * 应付截止日期
     */
    @TableField("due_date")
    private LocalDate dueDate;

    /**
     * 费用周期开始
     */
    @TableField("period_start")
    private LocalDate periodStart;

    /**
     * 费用周期结束
     */
    @TableField("period_end")
    private LocalDate periodEnd;

    /**
     * 计划金额
     */
    @TableField("plan_amount")
    private BigDecimal planAmount;

    /**
     * 已付金额
     */
    @TableField("paid_amount")
    private BigDecimal paidAmount;

    /**
     * 滞纳金
     */
    @TableField("late_fee_amount")
    private BigDecimal lateFeeAmount;

    /**
     * 状态(PENDING/CONFIRMED/PAID/PARTIAL/OVERDUE/REVIEWING)
     */
    @TableField("status")
    private String status;

    /**
     * 审批流程实例ID
     */
    @TableField("approval_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    /**
     * 审批状态(PENDING/APPROVING/APPROVED/REJECTED)
     */
    @TableField("approval_status")
    private String approvalStatus;

    /**
     * 逾期天数
     */
    @TableField("overdue_days")
    private Integer overdueDays;

    /**
     * 付款时间
     */
    @TableField("paid_time")
    private LocalDateTime paidTime;

    /**
     * 商户确认时间
     */
    @TableField("merchant_confirmed_time")
    private LocalDateTime merchantConfirmedTime;

    /**
     * 开票状态: NONE/APPLIED/INVOICING/INVOICED/FAILED/RED_FLUSHED
     */
    @TableField("invoice_status")
    private String invoiceStatus;

    /**
     * 凭证数量
     */
    @TableField("voucher_count")
    private Integer voucherCount;

    /**
     * 最后凭证时间
     */
    @TableField("last_voucher_time")
    private LocalDateTime lastVoucherTime;

    /**
     * 付款渠道: MANUAL/WECHAT/ALIPAY/UNION
     */
    @TableField("payment_channel")
    private String paymentChannel;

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
}
