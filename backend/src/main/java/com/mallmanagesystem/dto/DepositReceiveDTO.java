package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 保证金收款确认DTO
 */
@Data
public class DepositReceiveDTO {

    /** 保证金ID */
    private Long depositId;

    /** 收款金额 */
    private BigDecimal amount;

    /** 收款日期 */
    private String receiveDate;

    /** 收款方式 */
    private String receiveMethod;

    /** 收款凭证文件URL */
    private String receiveVoucher;

    /** 备注 */
    private String remark;
}
