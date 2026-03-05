package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.SysNotification;
import com.mallmanagesystem.vo.NotificationVO;

import java.util.List;
import java.util.Map;

/**
 * 系统通知服务接口
 */
public interface INotificationService extends IService<SysNotification> {

    /**
     * 分页查询通知列表
     */
    PageResult<NotificationVO> getNotificationPage(Long userId, String type, Integer readStatus, Integer page, Integer size);

    /**
     * 分页查询通知列表（支持按业务类型过滤）
     * @param bizTypes 业务类型过滤，逗号分隔，如 "WORK_ORDER,BILLING"，null表示不限制
     */
    PageResult<NotificationVO> getNotificationPage(Long userId, String type, Integer readStatus, Integer page, Integer size, String bizTypes);

    /**
     * 获取未读通知数量
     */
    long getUnreadCount(Long userId);

    /**
     * 按类型获取未读数量
     */
    Map<String, Long> getUnreadCountByType(Long userId);

    /**
     * 标记单条已读
     */
    boolean markAsRead(Long id, Long userId);

    /**
     * 批量标记已读
     */
    boolean batchMarkAsRead(List<Long> ids, Long userId);

    /**
     * 标记全部已读
     */
    boolean markAllAsRead(Long userId);

    /**
     * 发送通知（写入DB + WebSocket推送）
     */
    void sendNotification(Long userId, String type, String title, String content, String link, String bizType, Long bizId, String priority);

    /**
     * 批量发送通知（给多个用户）
     */
    void batchSendNotification(List<Long> userIds, String type, String title, String content, String link, String bizType, Long bizId, String priority);
}
