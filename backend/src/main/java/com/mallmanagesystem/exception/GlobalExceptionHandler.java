package com.mallmanagesystem.exception;

import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常 - common包（全项目Service统一使用）
     */
    @ExceptionHandler(com.mallmanagesystem.common.BusinessException.class)
    public Result<Void> handleCommonBusinessException(com.mallmanagesystem.common.BusinessException e, HttpServletRequest request) {
        log.error("业务异常 URL: {}, 错误信息: {}", request.getRequestURI(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 处理业务异常 - exception包（兼容旧代码）
     */
    @ExceptionHandler(com.mallmanagesystem.exception.BusinessException.class)
    public Result<Void> handleExceptionBusinessException(com.mallmanagesystem.exception.BusinessException e, HttpServletRequest request) {
        log.error("业务异常 URL: {}, 错误信息: {}", request.getRequestURI(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 处理参数验证异常 - @RequestBody参数验证失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e, HttpServletRequest request) {
        List<FieldError> fieldErrors = e.getBindingResult().getFieldErrors();
        String errorMessage = fieldErrors.stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("参数验证失败 URL: {}, 错误信息: {}", request.getRequestURI(), errorMessage);
        return Result.validateFailed("参数验证失败: " + errorMessage);
    }

    /**
     * 处理参数绑定异常 - 表单参数验证失败
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleBindException(BindException e, HttpServletRequest request) {
        List<FieldError> fieldErrors = e.getBindingResult().getFieldErrors();
        String errorMessage = fieldErrors.stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("参数绑定失败 URL: {}, 错误信息: {}", request.getRequestURI(), errorMessage);
        return Result.validateFailed("参数绑定失败: " + errorMessage);
    }

    /**
     * 处理约束违反异常 - @RequestParam/@PathVariable参数验证失败
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleConstraintViolationException(ConstraintViolationException e, HttpServletRequest request) {
        Set<ConstraintViolation<?>> violations = e.getConstraintViolations();
        String errorMessage = violations.stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));

        log.warn("约束验证失败 URL: {}, 错误信息: {}", request.getRequestURI(), errorMessage);
        return Result.validateFailed("约束验证失败: " + errorMessage);
    }

    /**
     * 处理非法参数异常
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException e, HttpServletRequest request) {
        log.warn("非法参数 URL: {}, 错误信息: {}", request.getRequestURI(), e.getMessage());
        return Result.validateFailed("参数错误: " + e.getMessage());
    }

    /**
     * 处理路径/参数类型转换异常（如 /{id} 传入非数字）→ 返回 400 而非 500
     */
    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleTypeMismatchException(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        log.warn("参数类型错误 URL: {}, 参数: {}, 值: {}", request.getRequestURI(), e.getName(), e.getValue());
        return Result.validateFailed("参数格式错误，请检查请求参数");
    }

    /**
     * 处理数字格式异常
     */
    @ExceptionHandler(java.lang.NumberFormatException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleNumberFormatException(java.lang.NumberFormatException e, HttpServletRequest request) {
        log.warn("数字格式错误 URL: {}, 错误: {}", request.getRequestURI(), e.getMessage());
        return Result.validateFailed("数字参数格式错误");
    }

    /**
     * 处理空指针异常
     */
    @ExceptionHandler(NullPointerException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleNullPointerException(NullPointerException e, HttpServletRequest request) {
        log.error("空指针异常 URL: {}", request.getRequestURI(), e);
        return Result.error("系统内部错误，请联系管理员");
    }

    /**
     * 处理其他运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        log.error("运行时异常 URL: {}, 错误信息: {}", request.getRequestURI(), e.getMessage(), e);
        return Result.error("系统内部错误，请联系管理员");
    }

    /**
     * 处理所有其他异常
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        log.error("未知异常 URL: {}, 错误信息: {}", request.getRequestURI(), e.getMessage(), e);
        return Result.error("系统异常，请联系管理员");
    }
}