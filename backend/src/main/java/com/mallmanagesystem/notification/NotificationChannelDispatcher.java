package com.mallmanagesystem.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 通知渠道分发器
 * <p>
 * Spring自动注入所有 {@link NotificationChannel} 实现，
 * 逐一调用已启用的渠道进行通知分发。
 * 新增渠道（如短信、邮件）只需实现接口并注册为Bean，无需修改此类。
 * </p>
 */
@Slf4j
@Component
public class NotificationChannelDispatcher {

    private final List<NotificationChannel> channels;

    public NotificationChannelDispatcher(List<NotificationChannel> channels) {
        this.channels = channels;
        log.info("通知渠道分发器初始化，已加载 {} 个渠道: {}", channels.size(),
                channels.stream().map(NotificationChannel::getChannelType)
                        .reduce((a, b) -> a + ", " + b).orElse("无"));
    }

    /**
     * 向所有已启用渠道分发通知（无渠道过滤）
     */
    public void dispatch(List<Long> userIds, String type, String title, String content,
                         String link, String bizType, Long bizId, String priority) {
        dispatch(userIds, type, title, content, link, bizType, bizId, priority, null);
    }

    /**
     * 向指定渠道分发通知
     *
     * @param targetChannels 渠道列表（null/空表示所有已启用渠道）
     */
    public void dispatch(List<Long> userIds, String type, String title, String content,
                         String link, String bizType, Long bizId, String priority,
                         List<String> targetChannels) {
        if (userIds == null || userIds.isEmpty()) {
            log.warn("通知分发跳过：收件人列表为空, title={}", title);
            return;
        }

        for (NotificationChannel channel : this.channels) {
            if (!channel.isEnabled()) {
                continue;
            }
            // 渠道过滤：targetChannels 不为空时，只发送匹配的渠道
            if (targetChannels != null && !targetChannels.isEmpty()) {
                boolean matched = false;
                for (String ch : targetChannels) {
                    if (channel.getChannelType().equalsIgnoreCase(ch)) {
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    log.debug("渠道 {} 不在目标渠道列表中，跳过: {}", channel.getChannelType(), targetChannels);
                    continue;
                }
            }
            try {
                channel.send(userIds, type, title, content, link, bizType, bizId, priority);
                log.debug("渠道 {} 分发成功: title={}, userCount={}", channel.getChannelType(), title, userIds.size());
            } catch (Exception e) {
                log.error("渠道 {} 分发失败: title={}", channel.getChannelType(), title, e);
            }
        }
    }
}
