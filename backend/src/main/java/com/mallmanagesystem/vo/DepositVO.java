package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 保证金详情VO
 */
@Data
public class DepositVO {

    private Long id;
    private String depositNo;
    private Long merchantId;
    private String merchantName;
    private Long contractId;
    private String contractNo;

    private String depositType;
    private String depositTypeName;
    private Long feeItemId;
    private String feeItemName;
    private String sourceType;
    private String sourceTypeName;
    private Long sourceId;
    private String sourceNo;

    private BigDecimal totalAmount;
    private BigDecimal deductedAmount;
    private BigDecimal refundedAmount;
    private BigDecimal balance;

    private String status;
    private String statusName;

    private LocalDate receiveDate;
    private String receiveMethod;
    private String receiveMethodName;
    private String receiveVoucher;
    private String receiveBy;
    private String receiptNo;

    private Integer isIntention;
    private Long intentionId;
    private Integer convertedToContract;
    private Long convertedDepositId;

    private String remark;

    private String createBy;
    private LocalDateTime createTime;

    /** 操作记录时间线 */
    private List<DepositRecordVO> records;

    // ========== 类型名称映射 ==========
    public String getDepositTypeName() {
        if (depositType == null) return null;
        switch (depositType) {
            case "RENT_DEPOSIT": return "租赁押金";
            case "PROPERTY_DEPOSIT": return "物业押金";
            case "RENOVATION_DEPOSIT": return "装修保证金";
            case "UTILITY_DEPOSIT": return "水电押金";
            case "INTENTION_DEPOSIT": return "意向金";
            default: return depositType;
        }
    }

    public String getStatusName() {
        if (status == null) return null;
        switch (status) {
            case "PENDING": return "待收";
            case "COLLECTED": return "已收";
            case "DEDUCTING": return "扣款中";
            case "REFUNDING": return "退款中";
            case "REFUNDED": return "已退";
            case "CLOSED": return "已结清";
            default: return status;
        }
    }

    public String getReceiveMethodName() {
        if (receiveMethod == null) return null;
        switch (receiveMethod) {
            case "BANK_TRANSFER": return "银行转账";
            case "CASH": return "现金";
            case "CHECK": return "支票";
            case "OTHER": return "其他";
            default: return receiveMethod;
        }
    }
}
