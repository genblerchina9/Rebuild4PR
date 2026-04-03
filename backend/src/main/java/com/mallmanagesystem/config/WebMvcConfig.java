package com.mallmanagesystem.config;

import com.mallmanagesystem.interceptor.ApiLogInterceptor;
import com.mallmanagesystem.interceptor.DataScopeCleanupInterceptor;
import com.mallmanagesystem.interceptor.JwtInterceptor;
import com.mallmanagesystem.interceptor.PerformanceMonitorInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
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
    private final DataScopeCleanupInterceptor dataScopeCleanupInterceptor;

    @Value("${system.upload-path:D:/upload}")
    private String uploadPath;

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

        // 数据权限ThreadLocal清理 - 必须在所有拦截器之后执行
        registry.addInterceptor(dataScopeCleanupInterceptor)
                .addPathPatterns("/**")
                .order(10);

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

    /**
     * 静态资源配置 - 上传文件访问
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置上传文件的访问路径
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/");
    }
}