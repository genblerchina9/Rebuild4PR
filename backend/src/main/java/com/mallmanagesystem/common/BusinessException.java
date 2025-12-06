package com.mallmanagesystem.common;

import lombok.Getter;

/**
 * 业务异常类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * 错误码
     */
    private final int code;

    /**
     * 错误消息
     */
    private final String message;

    /**
     * 构造方法
     *
     * @param message 错误消息
     */
    public BusinessException(String message) {
        this(500, message);
    }

    /**
     * 构造方法
     *
     * @param code    错误码
     * @param message 错误消息
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    /**
     * 构造方法
     *
     * @param message   错误消息
     * @param throwable 异常信息
     */
    public BusinessException(String message, Throwable throwable) {
        super(message, throwable);
        this.code = 500;
        this.message = message;
    }

    /**
     * 构造方法
     *
     * @param code      错误码
     * @param message   错误消息
     * @param throwable 异常信息
     */
    public BusinessException(int code, String message, Throwable throwable) {
        super(message, throwable);
        this.code = code;
        this.message = message;
    }

    /**
     * 创建未找到异常
     *
     * @param message 错误消息
     * @return 业务异常
     */
    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    /**
     * 创建数据未找到异常
     *
     * @param message 错误消息
     * @return 业务异常
     */
    public static BusinessException dataNotFound(String message) {
        return new BusinessException(404, message);
    }

    /**
     * 创建系统异常
     *
     * @param message 错误消息
     * @return 业务异常
     */
    public static BusinessException systemError(String message) {
        return new BusinessException(500, message);
    }

    /**
     * 创建验证失败异常
     *
     * @param message 错误消息
     * @return 业务异常
     */
    public static BusinessException validateFailed(String message) {
        return new BusinessException(400, message);
    }

    /**
     * 创建请求参数异常
     *
     * @param message 错误消息
     * @return 业务异常
     */
    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }

    /**
     * 创建未授权异常
     *
     * @param message 错误消息
     * @return 业务异常
     */
    public static BusinessException unauthorized(String message) {
        return new BusinessException(401, message);
    }
}