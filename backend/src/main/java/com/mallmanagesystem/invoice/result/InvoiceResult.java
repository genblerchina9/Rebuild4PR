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
     * 发票金额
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
     * 平台返回的原始数据
     */
    private Map<String, Object> rawData;

    /**
     * 平台请求ID（用于排查）
     */
    private String platformRequestId;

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