package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysNotification;
import com.mallmanagesystem.vo.NotificationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 系统通知Mapper
 */
@Mapper
public interface SysNotificationMapper extends BaseMapper<SysNotification> {

    /**
     * 查询用户通知列表（分页）
     */
    List<NotificationVO> selectNotificationPage(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("readStatus") Integer readStatus,
            @Param("offset") long offset,
            @Param("size") long size
    );

    /**
     * 查询用户通知列表（分页，支持按业务类型过滤）
     */
    List<NotificationVO> selectNotificationPage(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("readStatus") Integer readStatus,
            @Param("offset") long offset,
            @Param("size") long size,
            @Param("bizTypes") String bizTypes
    );

    /**
     * 查询用户通知总数
     */
    long selectNotificationCount(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("readStatus") Integer readStatus
    );

    /**
     * 查询用户通知总数（支持按业务类型过滤）
     */
    long selectNotificationCount(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("readStatus") Integer readStatus,
            @Param("bizTypes") String bizTypes
    );

    /**
     * 查询用户未读通知数量
     */
    long selectUnreadCount(@Param("userId") Long userId);

    /**
     * 按类型统计未读数量
     */
    long selectUnreadCountByType(@Param("userId") Long userId, @Param("type") String type);

    /**
     * 标记单条通知已读
     */
    @Update("UPDATE sys_notification SET read_status = 1, read_time = NOW() WHERE id = #{id} AND user_id = #{userId} AND read_status = 0")
    int markAsRead(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 批量标记已读
     */
    int batchMarkAsRead(@Param("ids") List<Long> ids, @Param("userId") Long userId);

    /**
     * 标记用户所有通知已读
     */
    @Update("UPDATE sys_notification SET read_status = 1, read_time = NOW() WHERE user_id = #{userId} AND read_status = 0")
    int markAllAsRead(@Param("userId") Long userId);

    /**
     * 去重查询：统计指定业务类型+业务ID+通知类型在指定时间范围内的通知数量
     * 用于定时任务避免重复发送通知
     */
    int countByBizAndType(@Param("bizType") String bizType, @Param("bizId") Long bizId,
                          @Param("type") String type, @Param("hoursAgo") int hoursAgo);

    /**
     * 删除超过指定天数的已读通知
     * 用于定时归档，避免 sys_notification 表无限增长
     *
     * @param days 保留天数（超过此天数的已读通知将被删除）
     * @return 删除条数
     */
    @Update("DELETE FROM sys_notification WHERE read_status = 1 AND read_time IS NOT NULL AND read_time < DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    int deleteArchivedReadNotifications(@Param("days") int days);
}
