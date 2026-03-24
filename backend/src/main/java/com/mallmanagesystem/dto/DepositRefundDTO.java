package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 发起退款DTO
 */
@Data
public class DepositRefundDTO {

    /** 保证金ID */
    private Long depositId;

    /** 退款金额 */
    private BigDecimal amount;

    /** 退款原因类型：NORMAL/OTHER */
    private String reasonType;

    /** 退款说明 */
    private String reason;

    /** 收款账户信息（商户银行账户） */
    private String bankAccount;

    /** 凭证文件列表 */
    private List<DepositDeductDTO.VoucherItem> vouchers;
}
