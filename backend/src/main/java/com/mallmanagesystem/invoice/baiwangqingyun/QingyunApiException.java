package com.mallmanagesystem.invoice.baiwangqingyun;

/**
 * 百望青云 API 异常类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-17
 */
public class QingyunApiException extends RuntimeException {

    private String code;
    private String message;

    public QingyunApiException(String message) {
        super(message);
        this.message = message;
    }

    public QingyunApiException(String code, String message) {
        super(code + ": " + message);
        this.code = code;
        this.message = message;
    }

    public QingyunApiException(String code, String message, Throwable cause) {
        super(code + ": " + message, cause);
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
