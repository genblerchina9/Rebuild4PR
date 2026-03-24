package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 保证金操作记录VO
 */
@Data
public class DepositRecordVO {

    private Long id;
    private String recordNo;
    private Long depositId;
    private String depositNo;
    private Long merchantId;
    private String merchantName;

    private String recordType;
    private String recordTypeName;

    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;

    private String reasonType;
    private String reasonTypeName;
    private String reason;

    private String relatedType;
    private Long relatedId;
    private String relatedNo;

    private Integer needApproval;
    private String approvalStatus;
    private String approvalStatusName;
    private Long workflowInstanceId;

    private String applyBy;
    private LocalDateTime applyTime;
    private String approveBy;
    private LocalDateTime approveTime;
    private String approveRemark;

    private String executeStatus;
    private String executeStatusName;
    private String executeBy;
    private LocalDateTime executeTime;
    private String executeVoucher;
    private String executeRemark;

    private String createBy;
    private LocalDateTime createTime;

    /** 凭证附件列表 */
    private List<DepositVoucherVO> vouchers;

    // ========== 名称映射 ==========
    public String getRecordTypeName() {
        if (recordType == null) return null;
        switch (recordType) {
            case "RECEIVE": return "收缴";
            case "DEDUCT": return "扣款";
            case "REFUND": return "退款";
            case "CONVERT": return "转换";
            case "OFFSET": return "抵扣";
            default: return recordType;
        }
    }

    public String getReasonTypeName() {
        if (reasonType == null) return null;
        switch (reasonType) {
            case "ARREARS": return "欠费抵扣";
            case "BREACH": return "违约扣款";
            case "DAMAGE": return "损坏赔偿";
            case "NORMAL": return "正常退款";
            case "OTHER": return "其他";
            default: return reasonType;
        }
    }

    public String getApprovalStatusName() {
        if (approvalStatus == null) return null;
        switch (approvalStatus) {
            case "PENDING": return "待审批";
            case "APPROVED": return "已通过";
            case "REJECTED": return "已驳回";
            default: return approvalStatus;
        }
    }

    public String getExecuteStatusName() {
        if (executeStatus == null) return null;
        switch (executeStatus) {
            case "PENDING": return "待执行";
            case "EXECUTED": return "已执行";
            case "CANCELLED": return "已取消";
            default: return executeStatus;
        }
    }
}
