package com.mallmanagesystem.event;

import com.mallmanagesystem.notification.NotificationChannelDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 通知事件监听器
 * 异步处理通知事件，通过渠道分发器分发到所有已启用渠道
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationChannelDispatcher channelDispatcher;

    @Async
    @EventListener
    public void handleNotificationEvent(NotificationEvent event) {
        log.info("收到通知事件: type={}, title={}, userCount={}",
                event.getType(), event.getTitle(), event.getUserIds().size());
        try {
            channelDispatcher.dispatch(
                    event.getUserIds(),
                    event.getType(),
                    event.getTitle(),
                    event.getContent(),
                    event.getLink(),
                    event.getBizType(),
                    event.getBizId(),
                    event.getPriority()
            );
        } catch (Exception e) {
            log.error("处理通知事件失败: type={}, title={}", event.getType(), event.getTitle(), e);
        }
    }
}
