package com.mallmanagesystem.dto;

import lombok.Data;

/**
 * 收款审核DTO
 */
@Data
public class PaymentRecordAuditDTO {

    /** 收款记录ID */
    private Long recordId;

    /** 审核意见（通过时可选，驳回时必填） */
    private String remark;
}
