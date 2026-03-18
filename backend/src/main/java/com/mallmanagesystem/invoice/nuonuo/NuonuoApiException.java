package com.mallmanagesystem.invoice.nuonuo;

/**
 * 诺诺平台业务异常
 * <p>
 * 诺诺接口返回 code != E0000 时抛出，与网络/系统异常区分。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-13
 */
public class NuonuoApiException extends RuntimeException {

    private final String errorCode;

    public NuonuoApiException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
