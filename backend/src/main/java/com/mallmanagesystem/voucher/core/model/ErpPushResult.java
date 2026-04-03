package com.mallmanagesystem.voucher.core.model;

import lombok.Data;

/**
 * ERP推送结果（通用）
 */
@Data
public class ErpPushResult {
    /** 是否成功 */
    private boolean success;
    /** 结果编码 */
    private String resultCode;
    /** 结果消息 */
    private String message;
    /** ERP返回的凭证号 */
    private String erpVoucherNo;
    /** 原始响应（调试用） */
    private String rawResponse;

    public static ErpPushResult success(String erpVoucherNo, String message) {
        ErpPushResult result = new ErpPushResult();
        result.setSuccess(true);
        result.setResultCode("0");
        result.setErpVoucherNo(erpVoucherNo);
        result.setMessage(message);
        return result;
    }

    public static ErpPushResult fail(String resultCode, String message) {
        ErpPushResult result = new ErpPushResult();
        result.setSuccess(false);
        result.setResultCode(resultCode);
        result.setMessage(message);
        return result;
    }
}
