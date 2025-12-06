package com.mallmanagesystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.web.authentication.dao.DaoAuthenticationProvider;

/**
 * Spring Security配置类 (修复版本兼容性问题)
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Configuration
@EnableWebSecurity
public class SecurityConfigFixed {

    /**
     * 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 认证提供者
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * 用户详情服务
     */
    @Bean
    public UserDetailsService userDetailsService() {
        // TODO: 实现用户详情服务
        return username -> {
            // 临时实现，需要连接数据库
            throw new RuntimeException("UserDetailsService not implemented yet");
        };
    }

    /**
     * JWT认证过滤器
     */
    @Bean
    public UsernamePasswordAuthenticationFilter authenticationJwtTokenFilter() {
        // TODO: 实现JWT过滤器
        return new UsernamePasswordAuthenticationFilter();
    }

    /**
     * 安全过滤器链配置
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF
                .csrf().disable()
                // 基于Token不需要session
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                // 请求授权配置
                .authorizeHttpRequests()
                // 允许访问的端点
                .requestMatchers(
                        "/auth/**",              // 认证相关接口
                        "/actuator/**",          // 监控端点
                        "/swagger-ui/**",        // Swagger UI
                        "/v3/api-docs/**",       // API文档
                        "/webjars/**",           // Swagger资源
                        "/swagger-resources/**", // Swagger资源
                        "/error"                 // 错误页面
                        ).permitAll()
                .anyRequest().authenticated()
                )
                // 异常处理
                .exceptionHandling()
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":403,\"message\":\"权限不足\"}");
                })
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"code\":401,\"message\":\"未授权访问\"}");
                })
                .and()
                .build();
    }
}