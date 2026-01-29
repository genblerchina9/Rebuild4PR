package com.mallmanagesystem.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.security.JwtAuthenticationFilter;
import com.mallmanagesystem.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Spring Security配置类 (修复版本兼容性问题)
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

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
        provider.setUserDetailsService(userDetailsService());
        return provider;
    }

    /**
     * 用户详情服务（简化版本，暂时使用硬编码用户）
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            // 简化版本：暂时使用硬编码的admin用户
            if ("admin".equals(username)) {
                org.springframework.security.core.userdetails.User.UserBuilder userBuilder =
                    org.springframework.security.core.userdetails.User.builder();
                return userBuilder
                    .username("admin")
                    .password("$2a$10$7JB720yubVSOfvWbfqnC7rOc48KzK5LHz5QZ9q2Lz5XK8qL9h2O9e") // 123456
                    .roles("ADMIN")
                    .build();
            } else {
                throw new org.springframework.security.core.userdetails.UsernameNotFoundException("用户不存在: " + username);
            }
        };
    }

    /**
     * 认证管理器
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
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
            // 启用CORS
            .and()
            .cors().configurationSource(corsConfigurationSource())
            .and()
            // 请求授权配置
            .authorizeHttpRequests(authz -> authz
                // 允许访问的端点
                .requestMatchers(
                    new AntPathRequestMatcher("/auth/**"),              // 认证相关接口
                    new AntPathRequestMatcher("/public/**"),            // 公开接口
                    new AntPathRequestMatcher("/health"),               // 健康检查
                    new AntPathRequestMatcher("/actuator/**"),          // 监控端点
                    new AntPathRequestMatcher("/swagger-ui/**"),        // Swagger UI
                    new AntPathRequestMatcher("/v3/api-docs/**"),       // API文档
                    new AntPathRequestMatcher("/webjars/**"),           // Swagger资源
                    new AntPathRequestMatcher("/swagger-resources/**"), // Swagger资源
                    new AntPathRequestMatcher("/database-fix/**"),      // 数据库修复接口（临时）
                    new AntPathRequestMatcher("/test/**"),              // 测试接口
                    new AntPathRequestMatcher("/simple/**"),            // 简单测试接口
                    new AntPathRequestMatcher("/rm-simple/**"),         // 简化版资源管理接口（测试）
                    new AntPathRequestMatcher("/api/permission-matrix/**"), // 权限矩阵接口
                    new AntPathRequestMatcher("/asset/**"),             // 资产管理接口（临时开放）
                    new AntPathRequestMatcher("/menu/**"),              // 菜单接口（临时开放）
                    new AntPathRequestMatcher("/user/**"),              // 用户接口（临时开放）
                    new AntPathRequestMatcher("/role/**"),              // 角色接口（临时开放）
                    new AntPathRequestMatcher("/dept/**"),              // 部门接口（临时开放）
                    new AntPathRequestMatcher("/workflow/**"),          // 工作流接口（临时开放）
                    new AntPathRequestMatcher("/error")                 // 错误页面
                ).permitAll()
                // 其他所有请求都需要身份验证
                .anyRequest().authenticated()
            )
            // 添加JWT认证过滤器
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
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
            });

        return http.build();
    }

    /**
     * CORS配置源
     */
    @Bean
    public org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource() {
        org.springframework.web.cors.CorsConfiguration configuration = new org.springframework.web.cors.CorsConfiguration();

        // 允许跨域的头部信息
        configuration.addAllowedHeader("*");
        // 允许跨域的方法
        configuration.addAllowedMethod("*");
        // 可访问的外部域
        configuration.addAllowedOriginPattern("*");
        // 需要跨域用户凭证（cookie、HTTP认证及客户端SSL证明等）
        configuration.setAllowCredentials(true);
        // 跨域允许时间
        configuration.setMaxAge(3600L);

        org.springframework.web.cors.UrlBasedCorsConfigurationSource source = new org.springframework.web.cors.UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}