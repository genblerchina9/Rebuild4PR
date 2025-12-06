package com.mallmanagesystem.config;

import com.mallmanagesystem.interceptor.ApiLogInterceptor;
import com.mallmanagesystem.interceptor.JwtInterceptor;
import com.mallmanagesystem.interceptor.PerformanceMonitorInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;
    private final ApiLogInterceptor apiLogInterceptor;
    private final PerformanceMonitorInterceptor performanceMonitorInterceptor;

    /**
     * 添加拦截器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 性能监控拦截器 - 拦截所有请求
        registry.addInterceptor(performanceMonitorInterceptor)
                .addPathPatterns("/**")
                .order(1); // 优先级设为1，最先执行

        // API日志拦截器 - 拦截所有请求
        registry.addInterceptor(apiLogInterceptor)
                .addPathPatterns("/**")
                .order(2); // 优先级设为2，后执行

        // 注意：JWT认证已通过Spring Security的JwtAuthenticationFilter处理
        // 不再需要单独的JWT拦截器
    }

    /**
     * 跨域配置
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}