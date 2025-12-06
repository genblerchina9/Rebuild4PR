package com.mallmanagesystem.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * API请求日志记录拦截器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@Component
public class ApiLogInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 生成请求ID
        String requestId = UUID.randomUUID().toString().replace("-", "");
        request.setAttribute("requestId", requestId);

        // 记录请求开始时间
        long startTime = System.currentTimeMillis();
        request.setAttribute("startTime", startTime);

        // 构建请求日志信息
        Map<String, Object> requestLog = new HashMap<>();
        requestLog.put("requestId", requestId);
        requestLog.put("method", request.getMethod());
        requestLog.put("url", request.getRequestURL().toString());
        requestLog.put("uri", request.getRequestURI());
        requestLog.put("queryString", request.getQueryString());
        requestLog.put("clientIp", getClientIp(request));
        requestLog.put("userAgent", request.getHeader("User-Agent"));
        requestLog.put("contentType", request.getContentType());

        // 记录请求头
        Map<String, String> headers = new HashMap<>();
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            // 过滤敏感信息头
            if (!isSensitiveHeader(headerName)) {
                headers.put(headerName, request.getHeader(headerName));
            }
        }
        requestLog.put("headers", headers);

        // 记录请求参数
        Map<String, String[]> parameters = request.getParameterMap();
        if (!parameters.isEmpty()) {
            Map<String, Object> filteredParams = new HashMap<>();
            parameters.forEach((key, values) -> {
                // 过滤敏感参数
                if (!isSensitiveParam(key)) {
                    filteredParams.put(key, values.length == 1 ? values[0] : values);
                } else {
                    filteredParams.put(key, "***");
                }
            });
            requestLog.put("parameters", filteredParams);
        }

        // 将请求日志信息存入request属性，以便在afterCompletion中使用
        request.setAttribute("requestLog", requestLog);

        // 记录请求开始日志
        log.info("API请求开始 - RequestId: {}, Method: {}, URI: {}, IP: {}",
                requestId, request.getMethod(), request.getRequestURI(), getClientIp(request));

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                               Object handler, Exception ex) throws Exception {
        try {
            // 获取请求开始时间
            Long startTime = (Long) request.getAttribute("startTime");
            long endTime = System.currentTimeMillis();
            long duration = endTime - (startTime != null ? startTime : endTime);

            // 获取请求日志信息
            @SuppressWarnings("unchecked")
            Map<String, Object> requestLog = (Map<String, Object>) request.getAttribute("requestLog");

            if (requestLog != null) {
                // 构建响应日志信息
                Map<String, Object> responseLog = new HashMap<>();
                responseLog.put("status", response.getStatus());
                responseLog.put("contentType", response.getContentType());
                responseLog.put("duration", duration + "ms");

                // 记录异常信息
                if (ex != null) {
                    responseLog.put("error", ex.getMessage());
                    log.error("API请求异常 - RequestId: {}, Error: {}",
                            requestLog.get("requestId"), ex.getMessage(), ex);
                }

                // 组合完整的API日志
                Map<String, Object> apiLog = new HashMap<>();
                apiLog.putAll(requestLog);
                apiLog.putAll(responseLog);

                // 根据响应状态码和请求耗时决定日志级别
                if (response.getStatus() >= 400 || duration > 5000 || ex != null) {
                    // 错误、慢请求或异常使用WARN级别
                    log.warn("API请求完成 - RequestId: {}, Method: {}, URI: {}, Status: {}, Duration: {}{}",
                            apiLog.get("requestId"),
                            apiLog.get("method"),
                            apiLog.get("uri"),
                            apiLog.get("status"),
                            apiLog.get("duration"),
                            ex != null ? ", Error: " + ex.getMessage() : "");
                } else {
                    // 正常请求使用INFO级别
                    log.info("API请求完成 - RequestId: {}, Method: {}, URI: {}, Status: {}, Duration: {}",
                            apiLog.get("requestId"),
                            apiLog.get("method"),
                            apiLog.get("uri"),
                            apiLog.get("status"),
                            apiLog.get("duration"));
                }

                // 详细日志（仅在DEBUG级别）
                if (log.isDebugEnabled()) {
                    log.debug("API详细日志 - RequestId: {}, 完整信息: {}",
                            apiLog.get("requestId"), objectMapper.writeValueAsString(apiLog));
                }
            }
        } catch (Exception e) {
            log.error("记录API日志时发生异常", e);
        }
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            // 多次反向代理后会有多个IP值，第一个为真实IP
            if (ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip;
        }

        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip;
        }

        ip = request.getHeader("Proxy-Client-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip;
        }

        ip = request.getHeader("WL-Proxy-Client-IP");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip;
        }

        return request.getRemoteAddr();
    }

    /**
     * 判断是否为敏感请求头
     */
    private boolean isSensitiveHeader(String headerName) {
        String lowerName = headerName.toLowerCase();
        return lowerName.contains("authorization") ||
               lowerName.contains("token") ||
               lowerName.contains("password") ||
               lowerName.contains("secret") ||
               lowerName.contains("key");
    }

    /**
     * 判断是否为敏感参数
     */
    private boolean isSensitiveParam(String paramName) {
        String lowerName = paramName.toLowerCase();
        return lowerName.contains("password") ||
               lowerName.contains("token") ||
               lowerName.contains("secret") ||
               lowerName.contains("key") ||
               lowerName.contains("auth");
    }
}