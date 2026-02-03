package com.mallmanagesystem.config;

import com.mallmanagesystem.websocket.MenuWebSocketHandler;
import com.mallmanagesystem.websocket.WebSocketAuthInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket配置类
 * 配置WebSocket端点和相关处理器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-03
 */
@Slf4j
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final MenuWebSocketHandler menuWebSocketHandler;
    private final WebSocketAuthInterceptor webSocketAuthInterceptor;

    /**
     * 注册WebSocket处理器
     */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 注册菜单WebSocket端点
        // 路径: /ws/menu
        // 使用Query参数传递Token: ws://host:port/ws/menu?token=xxx
        registry.addHandler(menuWebSocketHandler, "/ws/menu")
                .addInterceptors(webSocketAuthInterceptor)
                .setAllowedOriginPatterns("*"); // 生产环境应配置具体域名

        log.info("WebSocket端点已注册: /ws/menu");
    }
}
