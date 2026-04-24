package com.mallmanagesystem.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.entity.SysOperationLog;
import com.mallmanagesystem.service.IOperationLogService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 操作日志AOP切面
 * 拦截带有@Log注解的方法，自动记录操作日志
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class LogAspect {

    private final IOperationLogService operationLogService;
    private final ObjectMapper objectMapper;

    /**
     * 切入点：所有带@Log注解的方法
     */
    @Pointcut("@annotation(com.mallmanagesystem.annotation.Log)")
    public void logPointCut() {
    }

    /**
     * 环绕通知：记录操作日志及耗时
     */
    @Around("logPointCut()")
    public Object doAround(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object result = null;
        Exception exception = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            long costTime = System.currentTimeMillis() - startTime;
            handleLog(joinPoint, exception, result, costTime);
        }
    }

    /**
     * 处理日志记录
     */
    private void handleLog(ProceedingJoinPoint joinPoint, Exception e, Object result, long costTime) {
        try {
            // 获取@Log注解
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            Log logAnnotation = method.getAnnotation(Log.class);
            if (logAnnotation == null) {
                return;
            }

            // 构建日志实体
            SysOperationLog operationLog = new SysOperationLog();

            // 设置模块和功能信息
            operationLog.setModuleName(logAnnotation.module());
            operationLog.setFunctionName(logAnnotation.function());
            operationLog.setDescription(logAnnotation.description());
            operationLog.setBusinessType(logAnnotation.businessType().ordinal());

            // 设置操作类型
            String operationType = logAnnotation.operationType();
            if (operationType.isEmpty()) {
                operationType = mapBusinessTypeToOperationType(logAnnotation.businessType());
            }
            operationLog.setOperationType(operationType);

            // 设置方法信息
            String className = joinPoint.getTarget().getClass().getName();
            String methodName = method.getName();
            operationLog.setMethod(className + "." + methodName + "()");

            // 获取当前用户信息
            try {
                Long userId = SecurityUtils.getCurrentUserId();
                String username = SecurityUtils.getCurrentUsername();
                operationLog.setUserId(userId);
                // 对于登录接口，尝试从参数中提取用户名
                if ((username == null || "anonymousUser".equals(username))
                        && logAnnotation.businessType() == Log.BusinessType.LOGIN) {
                    username = extractUsernameFromArgs(joinPoint);
                }
                operationLog.setUsername(username != null && !"anonymousUser".equals(username) ? username : "anonymous");
            } catch (Exception ex) {
                operationLog.setUsername("anonymous");
                log.debug("获取当前用户信息失败: {}", ex.getMessage());
            }

            // 获取请求信息
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                operationLog.setOperationIp(getClientIp(request));
                operationLog.setOperationLocation(com.mallmanagesystem.util.IpRegionUtils.getRegion(operationLog.getOperationIp()));
                operationLog.setOperationUrl(request.getRequestURI());
                operationLog.setRequestMethod(request.getMethod());

                // 获取浏览器和操作系统信息
                String userAgent = request.getHeader("User-Agent");
                if (userAgent != null) {
                    operationLog.setBrowser(parseBrowser(userAgent));
                    operationLog.setOs(parseOs(userAgent));
                }
            }

            // 设置请求参数
            if (logAnnotation.saveRequestData()) {
                String params = getRequestParams(joinPoint);
                operationLog.setParams(truncate(params, 2000));
            }

            // 设置请求时间
            operationLog.setRequestTime(LocalDateTime.now());
            // 设置响应耗时（毫秒）
            operationLog.setResponseTime(costTime);

            if (e != null) {
                // 异常情况
                operationLog.setStatus(1);
                operationLog.setErrorMsg(truncate(e.getMessage(), 2000));
            } else {
                // 正常情况
                operationLog.setStatus(0);
                if (logAnnotation.saveResponseData() && result != null) {
                    try {
                        String resultStr = objectMapper.writeValueAsString(result);
                        operationLog.setResult(truncate(resultStr, 2000));
                    } catch (Exception ex) {
                        log.debug("序列化响应数据失败: {}", ex.getMessage());
                    }
                }
            }

            // 异步保存日志
            operationLogService.recordLogAsync(operationLog);

        } catch (Exception ex) {
            log.error("记录操作日志失败: {}", ex.getMessage(), ex);
        }
    }

    /**
     * 获取请求参数（脱敏处理）
     */
    private String getRequestParams(JoinPoint joinPoint) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            String[] paramNames = signature.getParameterNames();
            Object[] args = joinPoint.getArgs();

            if (paramNames == null || args == null || args.length == 0) {
                return "";
            }

            Map<String, Object> params = new HashMap<>();
            for (int i = 0; i < args.length; i++) {
                Object arg = args[i];
                // 过滤不需要序列化的参数类型
                if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse
                        || arg instanceof MultipartFile) {
                    continue;
                }
                String name = (paramNames.length > i) ? paramNames[i] : "arg" + i;
                // 过滤密码等敏感字段
                if ("password".equalsIgnoreCase(name) || "newPassword".equalsIgnoreCase(name)
                        || "oldPassword".equalsIgnoreCase(name)) {
                    params.put(name, "******");
                } else {
                    params.put(name, arg);
                }
            }

            // 序列化后进行敏感字段脱敏
            String jsonStr = objectMapper.writeValueAsString(params);
            return maskSensitiveFields(jsonStr);
        } catch (Exception e) {
            log.debug("获取请求参数失败: {}", e.getMessage());
            return "";
        }
    }

    /**
     * 从方法参数中提取用户名（用于登录接口）
     */
    private String extractUsernameFromArgs(JoinPoint joinPoint) {
        try {
            Object[] args = joinPoint.getArgs();
            for (Object arg : args) {
                if (arg == null) continue;
                // 通过反射获取username字段
                try {
                    java.lang.reflect.Method getUsername = arg.getClass().getMethod("getUsername");
                    Object username = getUsername.invoke(arg);
                    if (username instanceof String) {
                        return (String) username;
                    }
                } catch (NoSuchMethodException ignored) {
                    // 该参数没有getUsername方法，跳过
                }
            }
        } catch (Exception e) {
            log.debug("从参数提取用户名失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 对JSON字符串中的敏感字段进行脱敏
     */
    private String maskSensitiveFields(String json) {
        if (json == null) return null;
        // 替换 "password":"xxx" 格式的敏感字段
        return json.replaceAll("\"(password|newPassword|oldPassword|token|accessToken|refreshToken)\"\\s*:\\s*\"[^\"]*\"",
                "\"$1\":\"******\"");
    }

    /**
     * 将BusinessType映射为操作类型字符串
     */
    private String mapBusinessTypeToOperationType(Log.BusinessType businessType) {
        switch (businessType) {
            case INSERT: return "ADD";
            case UPDATE: return "UPDATE";
            case DELETE: return "DELETE";
            case GRANT: return "GRANT";
            case EXPORT: return "EXPORT";
            case IMPORT: return "IMPORT";
            case LOGIN: return "LOGIN";
            case LOGOUT: return "LOGOUT";
            case SELECT: return "QUERY";
            case CLEAN: return "DELETE";
            default: return "OTHER";
        }
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        // IPv6 loopback 转为 IPv4
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            ip = "127.0.0.1";
        }
        return ip;
    }

    /**
     * 从User-Agent解析浏览器
     */
    private String parseBrowser(String userAgent) {
        if (userAgent == null) return "Unknown";
        String ua = userAgent.toLowerCase();
        if (ua.contains("edg")) return "Edge";
        if (ua.contains("chrome")) return "Chrome";
        if (ua.contains("firefox")) return "Firefox";
        if (ua.contains("safari")) return "Safari";
        if (ua.contains("opera") || ua.contains("opr")) return "Opera";
        if (ua.contains("msie") || ua.contains("trident")) return "IE";
        return "Other";
    }

    /**
     * 从User-Agent解析操作系统
     */
    private String parseOs(String userAgent) {
        if (userAgent == null) return "Unknown";
        String ua = userAgent.toLowerCase();
        if (ua.contains("windows")) return "Windows";
        if (ua.contains("mac os")) return "macOS";
        if (ua.contains("linux")) return "Linux";
        if (ua.contains("android")) return "Android";
        if (ua.contains("iphone") || ua.contains("ipad")) return "iOS";
        return "Other";
    }

    /**
     * 截断字符串
     */
    private String truncate(String str, int maxLength) {
        if (str == null) return null;
        return str.length() > maxLength ? str.substring(0, maxLength) : str;
    }
}
