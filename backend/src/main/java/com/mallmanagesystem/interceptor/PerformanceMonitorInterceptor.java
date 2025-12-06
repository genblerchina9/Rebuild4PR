package com.mallmanagesystem.interceptor;

import com.mallmanagesystem.service.PerformanceMonitorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 性能监控拦截器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-30
 */
@Slf4j
@Component
public class PerformanceMonitorInterceptor implements HandlerInterceptor {

    @Autowired
    private PerformanceMonitorService performanceMonitorService;

    private static final String START_TIME_ATTR = "startTime";
    private static final String ENDPOINT_ATTR = "endpoint";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String endpoint = getEndpoint(request);
        long startTime = performanceMonitorService.recordRequestStart(endpoint);

        request.setAttribute(START_TIME_ATTR, startTime);
        request.setAttribute(ENDPOINT_ATTR, endpoint);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        try {
            Long startTime = (Long) request.getAttribute(START_TIME_ATTR);
            String endpoint = (String) request.getAttribute(ENDPOINT_ATTR);

            if (startTime != null && endpoint != null) {
                boolean isError = response.getStatus() >= 400 || ex != null;
                performanceMonitorService.recordRequestEnd(endpoint, startTime, isError);

                // 记录异常
                if (ex != null) {
                    log.error("请求处理异常：{} - {}", endpoint, ex.getMessage(), ex);
                }
            }
        } catch (Exception e) {
            log.error("性能监控记录失败", e);
        }
    }

    /**
     * 获取端点标识
     */
    private String getEndpoint(HttpServletRequest request) {
        String method = request.getMethod();
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();

        // 移除上下文路径
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }

        return method + " " + uri;
    }
}