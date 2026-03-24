package com.mallmanagesystem.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 保证金凭证VO
 */
@Data
public class DepositVoucherVO {

    private Long id;
    private Long recordId;
    private String voucherType;
    private String voucherTypeName;
    private String fileName;
    private String fileUrl;
    private Long fileSize;
    private String remark;
    private LocalDateTime createTime;

    public String getVoucherTypeName() {
        if (voucherType == null) return null;
        switch (voucherType) {
            case "CONTRACT_CLAUSE": return "合同条款";
            case "ARREARS_RECORD": return "欠费记录";
            case "BREACH_PHOTO": return "违约照片";
            case "DAMAGE_PHOTO": return "损坏照片";
            case "PAYMENT_VOUCHER": return "打款凭证";
            case "REFUND_VOUCHER": return "退款凭证";
            case "RECEIVE_VOUCHER": return "收款凭证";
            case "OTHER": return "其他";
            default: return voucherType;
        }
    }
}
