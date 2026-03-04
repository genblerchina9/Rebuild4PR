package com.mallmanagesystem.notification;

import com.mallmanagesystem.service.INotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 站内通知渠道实现
 * <p>
 * 委托现有 INotificationService 完成 DB持久化 + WebSocket实时推送。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InAppNotificationChannel implements NotificationChannel {

    private final INotificationService notificationService;

    @Override
    public String getChannelType() {
        return "IN_APP";
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void send(List<Long> userIds, String type, String title, String content,
                     String link, String bizType, Long bizId, String priority) {
        notificationService.batchSendNotification(userIds, type, title, content, link, bizType, bizId, priority);
    }
}
