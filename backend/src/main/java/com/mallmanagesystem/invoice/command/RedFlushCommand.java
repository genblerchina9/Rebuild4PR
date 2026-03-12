package com.mallmanagesystem.invoice.command;

import lombok.Data;

/**
 * 红冲指令
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class RedFlushCommand {

    /**
     * 原发票号码
     */
    private String originalInvoiceNo;

    /**
     * 红冲原因
     */
    private String reason;

    /**
     * 业务单号（需唯一）
     */
    private String billNo;
}