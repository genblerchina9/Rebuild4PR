package com.mallmanagesystem.sse;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * SSE Redis 订阅者
 * <p>
 * 监听 Redis Pub/Sub 频道，实现跨实例的消息推送：
 * <ul>
 *   <li>sse:notify — 点对点通知，仅持有目标用户的实例推送</li>
 *   <li>sse:broadcast — 广播，所有实例向本地连接推送</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SseRedisSubscriber implements MessageListener {

    private final SseEmitterManager emitterManager;

    /**
     * 处理 Redis 消息
     * <p>
     * 根据 channel 区分消息类型：
     * - sse:notify → sendToUser
     * - sse:broadcast → broadcast
     * </p>
     */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
        String body = new String(message.getBody(), StandardCharsets.UTF_8);

        try {
            JSONObject json = JSON.parseObject(body);
            String type = json.getString("type");

            if ("sse:notify".equals(channel)) {
                handleNotify(type, json);
            } else if ("sse:broadcast".equals(channel)) {
                handleBroadcast(type, json);
            } else {
                log.warn("未知的SSE Redis频道: {}", channel);
            }
        } catch (Exception e) {
            log.error("SSE Redis消息处理失败: channel={}", channel, e);
        }
    }

    /**
     * 处理点对点通知
     * 仅当目标用户在当前实例时才推送
     */
    @SuppressWarnings("unchecked")
    private void handleNotify(String type, JSONObject json) {
        Long userId = json.getLong("userId");
        if (userId == null) {
            log.warn("SSE点对点消息缺少userId");
            return;
        }

        // 只有本实例持有该用户的连接时才推送
        if (!emitterManager.isUserOnline(userId)) {
            return;
        }

        Map<String, Object> data = json.getObject("data", Map.class);
        boolean sent = emitterManager.sendToUser(userId, type, data);
        log.debug("SSE Redis点对点推送: userId={}, type={}, sent={}", userId, type, sent);
    }

    /**
     * 处理广播消息
     * <p>
     * 优先按 targetUserIds 精确推送（避免发布者所在实例被 Redis 回环广播命中
     * 导致目标用户列表中被排除的操作人反而收到自己发出的消息）。
     * 未带 targetUserIds 时退化为全广播，兼容其他场景。
     * </p>
     */
    @SuppressWarnings("unchecked")
    private void handleBroadcast(String type, JSONObject json) {
        Map<String, Object> data = json.getObject("data", Map.class);

        // 优先按 targetUserIds 精确推送
        JSONArray targetUserIds = json.getJSONArray("targetUserIds");
        if (targetUserIds != null && !targetUserIds.isEmpty()) {
            int sent = 0;
            for (int i = 0; i < targetUserIds.size(); i++) {
                Object uidObj = targetUserIds.get(i);
                if (uidObj == null) {
                    continue;
                }
                Long uid;
                try {
                    uid = Long.valueOf(uidObj.toString());
                } catch (NumberFormatException e) {
                    log.warn("SSE Redis广播消息中的 userId 格式非法: {}", uidObj);
                    continue;
                }
                if (emitterManager.isUserOnline(uid)) {
                    if (emitterManager.sendToUser(uid, type, data)) {
                        sent++;
                    }
                }
            }
            log.debug("SSE Redis精确推送: type={}, 目标数={}, 实推={}", type, targetUserIds.size(), sent);
            return;
        }

        // 未指定目标用户 → 全广播兜底
        int count = emitterManager.broadcast(type, data);
        log.debug("SSE Redis广播推送(全广播): type={}, 本实例推送数={}", type, count);
    }
}
