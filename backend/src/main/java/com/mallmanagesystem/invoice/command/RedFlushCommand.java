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

    /**
     * 发票类型：1=数电普票, 2=数电专票
     */
    private String invoiceType;

    /**
     * 购方名称（红字确认单申请必填）
     */
    private String buyerName;

    /**
     * 购方税号
     */
    private String buyerTaxNo;

    /**
     * 平台请求ID（原始开票请求的ID，数电票红冲可能需要）
     */
    private String platformRequestId;

    // ======== 诺诺专用字段（百旺冲红时忽略）========

    /**
     * 红字确认单编号（诺诺 fastInvoiceRed 必传）
     */
    private String redConfirmBillNo;

    /**
     * 红字确认单 uuid（诺诺 fastInvoiceRed 必传）
     */
    private String redConfirmBillUuid;

    /**
     * 原蓝票数电票号码，20位 allElectronicInvoiceNumber（诺诺蓝票为数电票时必传）
     */
    private String elecInvoiceNumber;
}