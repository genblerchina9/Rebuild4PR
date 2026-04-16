package com.mallmanagesystem.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 菜单WebSocket处理器
 * 负责管理WebSocket会话和广播菜单更新消息
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-03
 */
@Slf4j
@Component
public class MenuWebSocketHandler extends TextWebSocketHandler {

    /**
     * 存储所有WebSocket会话
     * Key: sessionId, Value: WebSocketSession
     */
    private static final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    /**
     * 存储用户ID与会话ID的映射
     * Key: userId, Value: sessionId
     * 注意：同一用户多次连接会覆盖之前的会话
     */
    private static final ConcurrentHashMap<Long, String> userSessionMap = new ConcurrentHashMap<>();

    /**
     * 连接建立时调用
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String sessionId = session.getId();
        Long userId = getUserIdFromSession(session);
        String username = getUsernameFromSession(session);

        // 存储会话
        sessions.put(sessionId, session);

        // 建立用户ID与会话ID的映射
        if (userId != null) {
            // 如果用户已有旧会话，先关闭旧会话
            String oldSessionId = userSessionMap.get(userId);
            if (oldSessionId != null && !oldSessionId.equals(sessionId)) {
                WebSocketSession oldSession = sessions.get(oldSessionId);
                if (oldSession != null && oldSession.isOpen()) {
                    log.info("关闭用户旧的WebSocket连接: userId={}, oldSessionId={}", userId, oldSessionId);
                    oldSession.close(CloseStatus.NORMAL.withReason("新连接已建立"));
                }
            }
            userSessionMap.put(userId, sessionId);
        }

        log.info("WebSocket连接建立: sessionId={}, userId={}, username={}, 当前在线人数={}",
                sessionId, userId, username, sessions.size());
    }

    /**
     * 连接关闭时调用
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String sessionId = session.getId();
        Long userId = getUserIdFromSession(session);

        // 移除会话
        sessions.remove(sessionId);

        // 移除用户映射（只有当前会话与映射一致时才移除）
        if (userId != null) {
            userSessionMap.remove(userId, sessionId);
        }

        log.info("WebSocket连接关闭: sessionId={}, userId={}, status={}, 当前在线人数={}",
                sessionId, userId, status, sessions.size());
    }

    /**
     * 处理文本消息
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        Long userId = getUserIdFromSession(session);

        try {
            JSONObject data = JSON.parseObject(payload);
            String type = data.getString("type");

            // 处理心跳消息
            if ("PING".equals(type)) {
                Map<String, Object> pongMap = new HashMap<>();
                pongMap.put("type", "PONG");
                pongMap.put("timestamp", System.currentTimeMillis());
                String pongMessage = JSON.toJSONString(pongMap);
                session.sendMessage(new TextMessage(pongMessage));
                log.debug("收到心跳PING, userId={}, 返回PONG", userId);
            } else if ("NOTIFICATION_ACK".equals(type)) {
                // 客户端确认已读通知（可选：前端也可直接调REST API）
                log.debug("收到通知确认: userId={}, data={}", userId, data);
            } else {
                log.debug("收到未知消息类型: type={}, userId={}", type, userId);
            }

        } catch (Exception e) {
            log.error("处理WebSocket消息失败: userId={}, payload={}", userId, payload, e);
        }
    }

    /**
     * 处理传输错误
     */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        Long userId = getUserIdFromSession(session);
        log.error("WebSocket传输错误: sessionId={}, userId={}", session.getId(), userId, exception);

        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }

    /**
     * 广播菜单更新通知
     * 向所有在线用户发送菜单更新消息
     *
     * @param menuId        菜单ID
     * @param operationType 操作类型（CREATE/UPDATE/DELETE）
     */
    public void broadcastMenuUpdate(Long menuId, String operationType) {
        Map<String, Object> msgMap = new HashMap<>();
        msgMap.put("type", "MENU_UPDATE");
        msgMap.put("menuId", String.valueOf(menuId));
        msgMap.put("operation", operationType);
        msgMap.put("timestamp", System.currentTimeMillis());
        String message = JSON.toJSONString(msgMap);

        int successCount = 0;
        int failCount = 0;

        for (Map.Entry<String, WebSocketSession> entry : sessions.entrySet()) {
            WebSocketSession session = entry.getValue();
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(message));
                    successCount++;
                }
            } catch (IOException e) {
                failCount++;
                log.error("发送WebSocket消息失败: sessionId={}", entry.getKey(), e);
            }
        }

        log.info("菜单更新广播完成: menuId={}, operation={}, 成功={}, 失败={}, 总在线={}",
                menuId, operationType, successCount, failCount, sessions.size());
    }

    /**
     * 向指定用户发送消息
     *
     * @param userId  用户ID
     * @param message 消息内容
     * @return 是否发送成功
     */
    public boolean sendToUser(Long userId, String message) {
        String sessionId = userSessionMap.get(userId);
        if (sessionId == null) {
            log.debug("用户不在线，无法发送消息: userId={}", userId);
            return false;
        }

        WebSocketSession session = sessions.get(sessionId);
        if (session == null || !session.isOpen()) {
            log.debug("用户会话已失效: userId={}, sessionId={}", userId, sessionId);
            userSessionMap.remove(userId, sessionId);
            return false;
        }

        try {
            session.sendMessage(new TextMessage(message));
            return true;
        } catch (IOException e) {
            log.error("发送消息失败: userId={}", userId, e);
            return false;
        }
    }

    /**
     * 获取当前在线用户数
     *
     * @return 在线用户数
     */
    public int getOnlineCount() {
        return sessions.size();
    }

    /**
     * 检查用户是否在线
     *
     * @param userId 用户ID
     * @return 是否在线
     */
    public boolean isUserOnline(Long userId) {
        String sessionId = userSessionMap.get(userId);
        if (sessionId == null) {
            return false;
        }
        WebSocketSession session = sessions.get(sessionId);
        return session != null && session.isOpen();
    }

    /**
     * 从会话中获取用户ID
     */
    private Long getUserIdFromSession(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        return userId != null ? (Long) userId : null;
    }

    /**
     * 从会话中获取用户名
     */
    private String getUsernameFromSession(WebSocketSession session) {
        Object username = session.getAttributes().get("username");
        return username != null ? (String) username : null;
    }
}
