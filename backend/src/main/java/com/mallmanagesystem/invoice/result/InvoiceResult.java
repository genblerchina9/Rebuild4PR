package com.mallmanagesystem.invoice.result;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 开票平台统一返回结果
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class InvoiceResult {

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 发票号码
     */
    private String invoiceNo;

    /**
     * 发票日期
     */
    private String invoiceDate;

    /**
     * 发票金额（含税）
     */
    private BigDecimal invoiceAmount;

    /**
     * PDF地址
     */
    private String pdfUrl;

    /**
     * 查验二维码
     */
    private String qrCode;

    /**
     * 诺诺开票流水号（invoiceSerialNum），用于后续查询
     */
    private String serialNo;

    /**
     * 数电票号码（诺诺 20 位 allElectronicInvoiceNumber）
     */
    private String elecInvoiceNumber;

    /**
     * 发票代码（12位）
     */
    private String invoiceCode;

    /**
     * 发票流水号
     */
    private String invoiceSerialNo;

    /**
     * 不含税金额
     */
    private BigDecimal exTaxAmount;

    /**
     * 税额
     */
    private BigDecimal taxAmount;

    /**
     * 数电票 OFD 原文地址
     */
    private String ofdUrl;

    /**
     * 数电票 XML 原文地址
     */
    private String xmlUrl;

    /**
     * 平台返回的原始数据
     */
    private Map<String, Object> rawData;

    /**
     * 平台请求ID（用于排查）
     */
    private String platformRequestId;

    /**
     * 发票状态（百望青云: 01=开票完成, 诺诺: 0=开票中, 1=开票完成, 2=已红冲）
     */
    private String invoiceStatus;

    /**
     * 发票类型（1=蓝票, 2=红票）
     */
    private String invoiceType;

    public static InvoiceResult success(String invoiceNo, String platformRequestId) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(true);
        result.setInvoiceNo(invoiceNo);
        result.setPlatformRequestId(platformRequestId);
        return result;
    }

    public static InvoiceResult failed(String errorCode, String errorMessage) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(false);
        result.setErrorCode(errorCode);
        result.setErrorMessage(errorMessage);
        return result;
    }

    public static InvoiceResult failed(String errorMessage) {
        return failed("UNKNOWN", errorMessage);
    }
}
