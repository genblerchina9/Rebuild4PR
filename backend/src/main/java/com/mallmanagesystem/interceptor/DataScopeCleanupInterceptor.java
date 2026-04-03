package com.mallmanagesystem.interceptor;

import com.mallmanagesystem.util.DataScopeHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 数据权限ThreadLocal清理拦截器
 * 在请求完成后清理DataScopeHelper的请求级缓存，防止ThreadLocal泄漏。
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
public class DataScopeCleanupInterceptor implements HandlerInterceptor {

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        DataScopeHelper.clearRequestCache();
    }
}
