package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 联营结算单实体
 *
 * @author system
 * @since 2026-03-28
 */
@Data
@TableName("business_settlement")
public class BusinessSettlement implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充当前登录组织） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 业务模式：JOINT 联营 / CONSIGNMENT 代销 / LEASE_UNIFIED 租赁统一收银 */
    @TableField("business_mode")
    private String businessMode;

    /** 业务部门ID（双线管理：物理线 shop_id + 业务线 dept_id） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 结算单号 */
    @TableField("settlement_no")
    private String settlementNo;
    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    /** 商户ID */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    /** 商户名称（冗余） */
    @TableField("merchant_name")
    private String merchantName;
    /** 结算月份（YYYY-MM） */
    @TableField("settlement_month")
    private String settlementMonth;
    /** 区段序号(从1开始) */
    @TableField("segment_index")
    private Integer segmentIndex;
    /** 当月总区段数 */
    @TableField("segment_count")
    private Integer segmentCount;
    /** 结算开始日期 */
    @TableField("settlement_start_date")
    private LocalDate settlementStartDate;
    /** 结算结束日期 */
    @TableField("settlement_end_date")
    private LocalDate settlementEndDate;

    /** 总销售额 */
    @TableField("total_sales")
    private BigDecimal totalSales;
    /** 现金销售 */
    @TableField("cash_sales")
    private BigDecimal cashSales;
    /** 微信销售 */
    @TableField("wechat_sales")
    private BigDecimal wechatSales;
    /** 支付宝销售 */
    @TableField("alipay_sales")
    private BigDecimal alipaySales;
    /** 银行卡销售 */
    @TableField("bank_sales")
    private BigDecimal bankSales;
    /** 其他销售 */
    @TableField("other_sales")
    private BigDecimal otherSales;
    /** 应用扣率（%） */
    @TableField("applied_rate")
    private BigDecimal appliedRate;
    /** 保底金额 */
    @TableField("guarantee_amount")
    private BigDecimal guaranteeAmount;
    /** 保底扣率（%） */
    @TableField("guarantee_rate")
    private BigDecimal guaranteeRate;
    /** 是否达成保底 */
    @TableField("guarantee_met")
    private Boolean guaranteeMet;
    /** 销售差额（未达标时） */
    @TableField("sales_shortfall")
    private BigDecimal salesShortfall;
    /** 基础分成 */
    @TableField("base_commission")
    private BigDecimal baseCommission;
    /** 超额分成 */
    @TableField("excess_commission")
    private BigDecimal excessCommission;
    /** 总分成 */
    @TableField("total_commission")
    private BigDecimal totalCommission;
    /** 支付手续费 */
    @TableField("payment_fee")
    private BigDecimal paymentFee;
    /** 调整金额 */
    @TableField("adjustment_amount")
    private BigDecimal adjustmentAmount;
    /** 应付金额 */
    @TableField("payable_amount")
    private BigDecimal payableAmount;
    /** 状态：DRAFT/CONFIRMED/SETTLED/PAID */
    @TableField("status")
    private String status;
    /** 审批状态(PENDING/APPROVING/APPROVED/REJECTED) */
    @TableField("approval_status")
    private String approvalStatus;
    /** 审批流程实例ID */
    @TableField("approval_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;
    /** 支付凭证 */
    @TableField("payment_voucher")
    private String paymentVoucher;
    /** 支付时间 */
    @TableField("payment_time")
    private LocalDateTime paymentTime;
    /** 支付操作人 */
    @TableField("payment_by")
    private String paymentBy;
    /** 供应商ID(代销模式) */
    @TableField("supplier_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;

    /** 供应商名称(代销模式) */
    @TableField("supplier_name")
    private String supplierName;

    /** 备注 */
    @TableField("remark")
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
