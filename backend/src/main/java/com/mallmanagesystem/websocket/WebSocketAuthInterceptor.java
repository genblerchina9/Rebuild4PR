package com.mallmanagesystem.websocket;

import com.mallmanagesystem.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.net.URI;
import java.util.Map;

/**
 * WebSocket认证拦截器
 * 用于验证WebSocket握手请求中的Token
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-03
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;

    /**
     * 握手前验证
     * 从Query参数中提取Token并验证
     *
     * @param request    HTTP请求
     * @param response   HTTP响应
     * @param wsHandler  WebSocket处理器
     * @param attributes 会话属性
     * @return true表示握手成功，false表示拒绝握手
     */
    @Override
    public boolean beforeHandshake(ServerHttpRequest request,
                                   ServerHttpResponse response,
                                   WebSocketHandler wsHandler,
                                   Map<String, Object> attributes) {
        try {
            URI uri = request.getURI();
            String query = uri.getQuery();

            // 从Query参数提取Token
            String token = extractToken(query);
            if (token == null || token.isEmpty()) {
                log.warn("WebSocket握手失败: 缺少token参数, URI={}", uri);
                return false;
            }

            // 验证Token是否过期
            if (jwtUtil.isTokenExpired(token)) {
                log.warn("WebSocket握手失败: token已过期");
                return false;
            }

            // 提取用户信息
            Long userId = jwtUtil.getUserIdFromToken(token);
            String username = jwtUtil.getUsernameFromToken(token);

            if (userId == null || username == null) {
                log.warn("WebSocket握手失败: 无法从token中提取用户信息");
                return false;
            }

            // 将用户信息存入会话属性
            attributes.put("userId", userId);
            attributes.put("username", username);
            attributes.put("token", token);

            log.info("WebSocket握手成功: userId={}, username={}", userId, username);
            return true;

        } catch (Exception e) {
            log.error("WebSocket握手异常", e);
            return false;
        }
    }

    /**
     * 握手后处理
     */
    @Override
    public void afterHandshake(ServerHttpRequest request,
                               ServerHttpResponse response,
                               WebSocketHandler wsHandler,
                               Exception exception) {
        if (exception != null) {
            log.error("WebSocket握手后发生异常", exception);
        }
    }

    /**
     * 从Query字符串中提取Token
     *
     * @param query Query字符串（如: token=xxx&other=yyy）
     * @return Token值，如果不存在则返回null
     */
    private String extractToken(String query) {
        if (query == null || query.isEmpty()) {
            return null;
        }

        String[] params = query.split("&");
        for (String param : params) {
            if (param.startsWith("token=")) {
                return param.substring(6);
            }
        }
        return null;
    }
}
