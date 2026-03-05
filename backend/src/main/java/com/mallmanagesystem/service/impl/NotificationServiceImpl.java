package com.mallmanagesystem.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.SysNotification;
import com.mallmanagesystem.mapper.SysNotificationMapper;
import com.mallmanagesystem.service.INotificationService;
import com.mallmanagesystem.vo.NotificationVO;
import com.mallmanagesystem.websocket.MenuWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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

    @Override
    public void batchSendNotification(List<Long> userIds, String type, String title, String content,
                                       String link, String bizType, Long bizId, String priority) {
        for (Long userId : userIds) {
            try {
                sendNotification(userId, type, title, content, link, bizType, bizId, priority);
            } catch (Exception e) {
                log.error("发送通知失败: userId={}, title={}", userId, title, e);
            }
        }
    }

    /**
     * 通过WebSocket推送通知给用户
     */
    private void pushToUser(Long userId, SysNotification notification) {
        try {
            Map<String, Object> msgMap = new HashMap<>();
            msgMap.put("type", "NOTIFICATION");
            Map<String, Object> dataMap = new HashMap<>();
            dataMap.put("id", notification.getId());
            dataMap.put("notificationType", notification.getType());
            dataMap.put("title", notification.getTitle());
            dataMap.put("content", notification.getContent() != null ? notification.getContent() : "");
            dataMap.put("link", notification.getLink() != null ? notification.getLink() : "");
            dataMap.put("bizType", notification.getBizType() != null ? notification.getBizType() : "");
            dataMap.put("priority", notification.getPriority());
            msgMap.put("data", dataMap);
            msgMap.put("timestamp", System.currentTimeMillis());

            String message = JSON.toJSONString(msgMap);
            boolean sent = webSocketHandler.sendToUser(userId, message);
            if (sent) {
                log.debug("通知推送成功: userId={}, title={}", userId, notification.getTitle());
            }
        } catch (Exception e) {
            log.error("WebSocket推送通知失败: userId={}", userId, e);
        }
    }
}
