package com.mallmanagesystem.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.config.SseRedisConfig;
import com.mallmanagesystem.entity.SysNotification;
import com.mallmanagesystem.mapper.SysNotificationMapper;
import com.mallmanagesystem.service.INotificationService;
import com.mallmanagesystem.sse.SseEmitterManager;
import com.mallmanagesystem.vo.NotificationVO;
import com.mallmanagesystem.websocket.MenuWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统通知服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<SysNotificationMapper, SysNotification>
        implements INotificationService {

    private final SysNotificationMapper notificationMapper;
    private final MenuWebSocketHandler webSocketHandler;
    private final SseEmitterManager sseEmitterManager;
    private final StringRedisTemplate redisTemplate;

    @Override
    public PageResult<NotificationVO> getNotificationPage(Long userId, String type, Integer readStatus, Integer page, Integer size) {
        return getNotificationPage(userId, type, readStatus, page, size, null);
    }

    @Override
    public PageResult<NotificationVO> getNotificationPage(Long userId, String type, Integer readStatus, Integer page, Integer size, String bizTypes) {
        long offset = (long) (page - 1) * size;
        List<NotificationVO> list = notificationMapper.selectNotificationPage(userId, type, readStatus, offset, size, bizTypes);
        long total = notificationMapper.selectNotificationCount(userId, type, readStatus, bizTypes);
        return PageResult.of(list, total, size, page);
    }

    @Override
    public long getUnreadCount(Long userId) {
        return notificationMapper.selectUnreadCount(userId);
    }

    @Override
    public Map<String, Long> getUnreadCountByType(Long userId) {
        Map<String, Long> result = new HashMap<>();
        result.put("BUSINESS", notificationMapper.selectUnreadCountByType(userId, "BUSINESS"));
        result.put("APPROVAL", notificationMapper.selectUnreadCountByType(userId, "APPROVAL"));
        result.put("SYSTEM", notificationMapper.selectUnreadCountByType(userId, "SYSTEM"));
        result.put("total", notificationMapper.selectUnreadCount(userId));
        return result;
    }

    @Override
    public boolean markAsRead(Long id, Long userId) {
        return notificationMapper.markAsRead(id, userId) > 0;
    }

    @Override
    public boolean batchMarkAsRead(List<Long> ids, Long userId) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        return notificationMapper.batchMarkAsRead(ids, userId) > 0;
    }

    @Override
    public boolean markAllAsRead(Long userId) {
        return notificationMapper.markAllAsRead(userId) >= 0;
    }

    @Override
    public void sendNotification(Long userId, String type, String title, String content,
                                  String link, String bizType, Long bizId, String priority) {
        // 1. 写入数据库
        SysNotification notification = new SysNotification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setLink(link);
        notification.setBizType(bizType);
        notification.setBizId(bizId);
        notification.setReadStatus(0);
        notification.setPriority(priority != null ? priority : "NORMAL");
        this.save(notification);

        // 2. WebSocket实时推送
        pushToUser(userId, notification);
    }

    /** 批量 insert 的单批大小，避免 SQL 语句过大 */
    private static final int BATCH_SIZE = 500;

    @Override
    public void batchSendNotification(List<Long> userIds, String type, String title, String content,
                                       String link, String bizType, Long bizId, String priority) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        // 1. 构造所有通知实体（DB 批量 insert，避免 N+1）
        List<SysNotification> notifications = new ArrayList<SysNotification>(userIds.size());
        String effectivePriority = priority != null ? priority : "NORMAL";
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            SysNotification n = new SysNotification();
            n.setUserId(userId);
            n.setType(type);
            n.setTitle(title);
            n.setContent(content);
            n.setLink(link);
            n.setBizType(bizType);
            n.setBizId(bizId);
            n.setReadStatus(0);
            n.setPriority(effectivePriority);
            notifications.add(n);
        }

        if (notifications.isEmpty()) {
            return;
        }

        try {
            // IService#saveBatch 会按 batchSize 分批拼 SQL，一次通知 100 人从 100 条 INSERT 降为 1 条
            this.saveBatch(notifications, BATCH_SIZE);
        } catch (Exception e) {
            log.error("通知批量入库失败，回退为逐条保存: userCount={}, title={}", notifications.size(), title, e);
            // 回退：逐条 save（保持至少部分能写入）
            for (SysNotification n : notifications) {
                try {
                    this.save(n);
                } catch (Exception ex) {
                    log.error("通知保存失败: userId={}, title={}", n.getUserId(), title, ex);
                }
            }
        }

        // 2. 推送（保持现有 per-user 推送逻辑：WebSocket + SSE + Redis 广播）
        for (SysNotification n : notifications) {
            if (n.getId() == null) {
                continue; // 入库失败的跳过推送
            }
            try {
                pushToUser(n.getUserId(), n);
            } catch (Exception e) {
                log.error("通知推送失败: userId={}, title={}", n.getUserId(), title, e);
            }
        }
    }

    /**
     * 推送通知给用户（WebSocket 给小程序端 + Redis Pub/Sub 给 Web SSE 端）
     * <p>
     * SSE 推送统一走 Redis Pub/Sub：本实例和其他实例的 SseRedisSubscriber 各自
     * 判断用户是否在本地连接，有则推送，无则跳过。避免本实例直推 + Redis 回环导致重复。
     * </p>
     */
    private void pushToUser(Long userId, SysNotification notification) {
        Map<String, Object> dataMap = new HashMap<String, Object>();
        dataMap.put("id", notification.getId());
        dataMap.put("notificationType", notification.getType());
        dataMap.put("title", notification.getTitle());
        dataMap.put("content", notification.getContent() != null ? notification.getContent() : "");
        dataMap.put("link", notification.getLink() != null ? notification.getLink() : "");
        dataMap.put("bizType", notification.getBizType() != null ? notification.getBizType() : "");
        dataMap.put("priority", notification.getPriority());

        // 1. WebSocket 推送（服务小程序端）
        try {
            Map<String, Object> msgMap = new HashMap<String, Object>();
            msgMap.put("type", "NOTIFICATION");
            msgMap.put("data", dataMap);
            msgMap.put("timestamp", System.currentTimeMillis());
            webSocketHandler.sendToUser(userId, JSON.toJSONString(msgMap));
        } catch (Exception e) {
            log.debug("WebSocket推送失败（小程序端）: userId={}", userId);
        }

        // 2. SSE 推送（统一走 Redis Pub/Sub，由各实例 SseRedisSubscriber 分发）
        try {
            Map<String, Object> redisMsg = new HashMap<String, Object>();
            redisMsg.put("type", "NOTIFICATION");
            redisMsg.put("userId", userId);
            redisMsg.put("data", dataMap);
            redisTemplate.convertAndSend(SseRedisConfig.CHANNEL_NOTIFY, JSON.toJSONString(redisMsg));
        } catch (Exception e) {
            // Redis 不可用时降级：直接本地 SSE 推送
            log.debug("Redis广播失败，降级为本地SSE直推: userId={}", userId);
            try {
                sseEmitterManager.sendToUser(userId, "NOTIFICATION", dataMap);
            } catch (Exception ex) {
                log.debug("SSE降级推送也失败: userId={}", userId);
            }
        }
    }
}
