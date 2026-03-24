package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 保证金操作记录实体
 */
@Data
@TableName("merchant_deposit_record")
public class MerchantDepositRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 记录编号 */
    private String recordNo;

    /** 保证金ID */
    private Long depositId;

    /** 保证金编号（冗余） */
    private String depositNo;

    /** 商户ID */
    private Long merchantId;

    /** 商户名称（冗余） */
    private String merchantName;

    /** 操作类型：RECEIVE收缴/DEDUCT扣款/REFUND退款/CONVERT转换/OFFSET抵扣申请 */
    private String recordType;

    /** 操作金额 */
    private BigDecimal amount;

    /** 操作前余额 */
    private BigDecimal balanceBefore;

    /** 操作后余额 */
    private BigDecimal balanceAfter;

    /** 原因类型：ARREARS欠费/BREACH违约/DAMAGE损坏/NORMAL正常退款/OTHER其他 */
    private String reasonType;

    /** 操作原因/说明 */
    private String reason;

    /** 关联类型：BILL/REFUND/CONTRACT/INTENTION */
    private String relatedType;

    /** 关联单据ID */
    private Long relatedId;

    /** 关联单号 */
    private String relatedNo;

    /** 是否需要审批 */
    private Integer needApproval;

    /** 审批状态：PENDING/APPROVED/REJECTED */
    private String approvalStatus;

    /** 工作流实例ID */
    private Long workflowInstanceId;

    /** 申请人 */
    private String applyBy;

    /** 申请时间 */
    private LocalDateTime applyTime;

    /** 审批人 */
    private String approveBy;

    /** 审批时间 */
    private LocalDateTime approveTime;

    /** 审批备注 */
    private String approveRemark;

    /** 执行状态：PENDING/EXECUTED/CANCELLED */
    private String executeStatus;

    /** 执行人 */
    private String executeBy;

    /** 执行时间 */
    private LocalDateTime executeTime;

    /** 执行凭证 */
    private String executeVoucher;

    /** 执行备注 */
    private String executeRemark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ========== 操作类型常量 ==========
    public static final String RECORD_TYPE_RECEIVE = "RECEIVE";
    public static final String RECORD_TYPE_DEDUCT = "DEDUCT";
    public static final String RECORD_TYPE_REFUND = "REFUND";
    public static final String RECORD_TYPE_CONVERT = "CONVERT";
    public static final String RECORD_TYPE_OFFSET = "OFFSET";

    // ========== 原因类型常量 ==========
    public static final String REASON_ARREARS = "ARREARS";
    public static final String REASON_BREACH = "BREACH";
    public static final String REASON_DAMAGE = "DAMAGE";
    public static final String REASON_NORMAL = "NORMAL";
    public static final String REASON_OTHER = "OTHER";

    // ========== 审批状态常量 ==========
    public static final String APPROVAL_PENDING = "PENDING";
    public static final String APPROVAL_APPROVED = "APPROVED";
    public static final String APPROVAL_REJECTED = "REJECTED";

    // ========== 执行状态常量 ==========
    public static final String EXECUTE_PENDING = "PENDING";
    public static final String EXECUTE_EXECUTED = "EXECUTED";
    public static final String EXECUTE_CANCELLED = "CANCELLED";
}
