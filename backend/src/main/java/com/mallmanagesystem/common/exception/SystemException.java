package com.mallmanagesystem.common.exception;

import lombok.Getter;

/**
 * 系统异常
 *
 * @author System
 * @version 1.0.0
 * @since 2025-10-25
 */
@Getter
public class SystemException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 错误码 */
    private int code;

    public SystemException(String message) {
        super(message);
        this.code = 500;
    }

    public SystemException(int code, String message) {
        super(message);
        this.code = code;
    }

    public SystemException(String message, Throwable cause) {
        super(message, cause);
        this.code = 500;
    }

    public SystemException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

}