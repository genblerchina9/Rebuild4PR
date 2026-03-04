package com.mallmanagesystem.notification;

import java.util.List;

/**
 * 通知渠道接口
 * <p>
 * 扩展点：实现此接口并注册为Spring Bean即可自动接入通知分发。
 * 例如：InAppNotificationChannel（站内信）、SmsChannel（短信）、EmailChannel（邮件）
 * </p>
 */
public interface NotificationChannel {

    /**
     * 渠道类型标识，如 "IN_APP", "SMS", "EMAIL"
     */
    String getChannelType();

    /**
     * 该渠道是否启用
     */
    boolean isEnabled();

    /**
     * 发送通知
     *
     * @param userIds  收件人用户ID列表
     * @param type     通知类型（BUSINESS / APPROVAL / SYSTEM）
     * @param title    通知标题
     * @param content  通知内容
     * @param link     关联链接
     * @param bizType  业务类型
     * @param bizId    业务ID
     * @param priority 优先级
     */
    void send(List<Long> userIds, String type, String title, String content,
              String link, String bizType, Long bizId, String priority);
}
