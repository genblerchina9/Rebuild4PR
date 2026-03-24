package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 发起扣款DTO
 */
@Data
public class DepositDeductDTO {

    /** 保证金ID */
    private Long depositId;

    /** 扣款金额 */
    private BigDecimal amount;

    /** 扣款原因类型：ARREARS/BREACH/DAMAGE/OTHER */
    private String reasonType;

    /** 扣款说明 */
    private String reason;

    /** 关联账单ID（欠费抵扣时必填） */
    private Long relatedBillId;

    /** 关联账单号 */
    private String relatedBillNo;

    /** 凭证文件列表 */
    private List<VoucherItem> vouchers;

    @Data
    public static class VoucherItem {
        /** 凭证类型 */
        private String voucherType;
        /** 文件名 */
        private String fileName;
        /** 文件URL */
        private String fileUrl;
        /** 文件大小 */
        private Long fileSize;
    }
}
