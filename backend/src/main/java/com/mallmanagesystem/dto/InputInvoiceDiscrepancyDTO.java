package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class InputInvoiceDiscrepancyDTO {

    /** 处理动作：FORCE_VERIFY-强制通过 / REJECT-退回 */
    private String action;

    /** 处理备注 */
    private String comment;

    /** 重新关联的账单ID（可选） */
    private Long billId;
}