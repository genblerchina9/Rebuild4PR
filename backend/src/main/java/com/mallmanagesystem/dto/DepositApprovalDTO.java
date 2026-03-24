package com.mallmanagesystem.dto;

import lombok.Data;

/**
 * 保证金审批DTO
 */
@Data
public class DepositApprovalDTO {

    /** 记录ID */
    private Long recordId;

    /** 审批备注 */
    private String remark;
}
