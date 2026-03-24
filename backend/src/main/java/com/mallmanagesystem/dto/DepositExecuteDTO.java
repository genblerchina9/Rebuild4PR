package com.mallmanagesystem.dto;

import lombok.Data;

/**
 * 保证金执行DTO（财务执行打款/扣款）
 */
@Data
public class DepositExecuteDTO {

    /** 记录ID */
    private Long recordId;

    /** 执行凭证 */
    private String executeVoucher;

    /** 执行备注 */
    private String remark;
}
