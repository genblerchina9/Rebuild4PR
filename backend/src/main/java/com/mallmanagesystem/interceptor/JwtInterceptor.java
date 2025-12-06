package com.mallmanagesystem.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * JWT身份验证拦截器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 不需要验证Token的路径
     */
    private static final List<String> EXCLUDE_PATHS = Arrays.asList(
            "/auth/login",
            "/auth/validate",
            "/public/**",
            "/health",
            "/error",
            "/actuator/**",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/webjars/**"
    );

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String requestUri = request.getRequestURI();
        String method = request.getMethod();

        log.debug("请求拦截: {} {}", method, requestUri);

        // 放行OPTIONS请求（解决跨域问题）
        if ("OPTIONS".equals(method)) {
            return true;
        }

        // 检查是否为排除路径
        if (isExcludePath(requestUri)) {
            log.debug("排除路径，放行: {}", requestUri);
            return true;
        }

        // 获取Token
        String token = getTokenFromRequest(request);
        if (token == null) {
            log.warn("请求未携带Token: {} {}", method, requestUri);
            handleUnauthorized(response, "请先登录");
            return false;
        }

        try {
            // 验证Token有效性
            String username = jwtUtil.getUsernameFromToken(token);
            Long userId = jwtUtil.getUserIdFromToken(token);

            if (username == null || userId == null) {
                log.warn("Token解析失败: {} {}", method, requestUri);
                handleUnauthorized(response, "Token无效");
                return false;
            }

            // 检查Token是否过期
            if (jwtUtil.isTokenExpired(token)) {
                log.warn("Token已过期: {} {}", method, requestUri);
                handleUnauthorized(response, "Token已过期");
                return false;
            }

            // 将用户信息存储到请求属性中，供后续使用
            request.setAttribute("username", username);
            request.setAttribute("userId", userId);
            request.setAttribute("token", token);

            log.debug("Token验证成功: username={}, userId={}, uri={}", username, userId, requestUri);
            return true;

        } catch (Exception e) {
            log.error("Token验证异常: {} {}", method, requestUri, e);
            handleUnauthorized(response, "Token验证失败");
            return false;
        }
    }

    /**
     * 检查是否为排除路径
     */
    private boolean isExcludePath(String requestUri) {
        return EXCLUDE_PATHS.stream().anyMatch(pattern -> {
            if (pattern.endsWith("/**")) {
                String prefix = pattern.substring(0, pattern.length() - 3);
                return requestUri.startsWith(prefix);
            } else {
                return requestUri.equals(pattern);
            }
        });
    }

    /**
     * 从请求中获取Token
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader(jwtUtil.getHeader());
        return jwtUtil.getTokenFromHeader(authHeader);
    }

    /**
     * 处理未授权响应
     */
    private void handleUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type, X-Requested-With");

        Result<Void> result = Result.unauthorized(message);
        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}