package com.mallmanagesystem.dto;

import lombok.Data;

/**
 * 意向金转换DTO
 */
@Data
public class DepositConvertDTO {

    /** 意向金保证金ID */
    private Long depositId;

    /** 转入的正式合同ID */
    private Long contractId;

    /** 转换后的保证金类型 */
    private String targetDepositType;

    /** 备注 */
    private String remark;
}
