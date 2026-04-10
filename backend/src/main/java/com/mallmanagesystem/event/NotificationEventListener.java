package com.mallmanagesystem.event;

import com.mallmanagesystem.notification.NotificationChannelDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 通知事件监听器
 * <p>
 * 异步处理通知事件，通过渠道分发器分发到所有已启用渠道。
 * </p>
 * <p>
 * 注意：这里使用 @EventListener 而不是 @TransactionalEventListener，因为：
 * 1. NotificationEvent 是在事务提交后发布的（由 WorkflowNodeNotificationHandler 触发）
 * 2. 此时已经没有事务上下文，@TransactionalEventListener 不会被触发
 * 3. 所以必须使用普通的 @EventListener
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationChannelDispatcher channelDispatcher;

    @Async("notificationExecutor")
    @EventListener
    public void handleNotificationEvent(NotificationEvent event) {
        log.info("收到通知事件: type={}, title={}, userCount={}, channels={}",
                event.getType(), event.getTitle(), event.getUserIds().size(), event.getChannels());
        try {
            channelDispatcher.dispatch(
                    event.getUserIds(),
                    event.getType(),
                    event.getTitle(),
                    event.getContent(),
                    event.getLink(),
                    event.getBizType(),
                    event.getBizId(),
                    event.getPriority(),
                    event.getChannels()
            );
        } catch (Exception e) {
            log.error("处理通知事件失败: type={}, title={}", event.getType(), event.getTitle(), e);
        }
    }
}
