package com.mallmanagesystem.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Collections;
import java.util.List;

/**
 * 通知事件
 * 业务模块通过发布此事件来触发通知推送
 */
@Getter
public class NotificationEvent extends ApplicationEvent {

    private final List<Long> userIds;
    private final String type;
    private final String title;
    private final String content;
    private final String link;
    private final String bizType;
    private final Long bizId;
    private final String priority;
    /** 通知渠道列表，如 ["IN_APP", "MINI_APP"]；null/空表示使用模板默认渠道 */
    private final List<String> channels;

    public NotificationEvent(Object source, List<Long> userIds, String type, String title,
                              String content, String link, String bizType, Long bizId, String priority) {
        this(source, userIds, type, title, content, link, bizType, bizId, priority, null);
    }

    public NotificationEvent(Object source, List<Long> userIds, String type, String title,
                              String content, String link, String bizType, Long bizId, String priority,
                              List<String> channels) {
        super(source);
        this.userIds = userIds;
        this.type = type;
        this.title = title;
        this.content = content;
        this.link = link;
        this.bizType = bizType;
        this.bizId = bizId;
        this.priority = priority;
        this.channels = channels;
    }

    /**
     * 快捷构造：发给单个用户
     */
    public static NotificationEvent of(Object source, Long userId, String type, String title,
                                         String content, String link, String bizType, Long bizId) {
        return new NotificationEvent(source, Collections.singletonList(userId), type, title, content, link, bizType, bizId, "NORMAL", null);
    }
}
