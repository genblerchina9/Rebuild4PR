package com.mallmanagesystem.exception;

import lombok.Getter;

/**
 * 业务异常类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;
    private final String message;

    public BusinessException(String message) {
        this(500, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public BusinessException(String message, Throwable cause) {
        this(500, message, cause);
    }

    public BusinessException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.message = message;
    }

    /**
     * 参数验证失败异常
     */
    public static BusinessException validateFailed(String message) {
        return new BusinessException(400, message);
    }

    /**
     * 错误请求异常
     */
    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }

    /**
     * 未授权异常
     */
    public static BusinessException unauthorized(String message) {
        return new BusinessException(401, message);
    }

    /**
     * 禁止访问异常
     */
    public static BusinessException forbidden(String message) {
        return new BusinessException(403, message);
    }

    /**
     * 资源不存在异常
     */
    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    /**
     * 数据不存在异常
     */
    public static BusinessException dataNotFound(String message) {
        return new BusinessException(404, message);
    }

    /**
     * 业务冲突异常
     */
    public static BusinessException conflict(String message) {
        return new BusinessException(409, message);
    }

    /**
     * 请求过于频繁（限流/锁定场景）。
     * 前端拦截器对 401 做强制登出处理，所以限流不能用 401，否则会被误判为登录态过期。
     */
    public static BusinessException tooManyRequests(String message) {
        return new BusinessException(429, message);
    }

    /**
     * 服务器内部错误异常
     */
    public static BusinessException internalError(String message) {
        return new BusinessException(500, message);
    }
}