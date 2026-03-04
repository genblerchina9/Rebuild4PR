package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.INotificationService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.NotificationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 通知消息Controller
 */
@Slf4j
@RestController
@RequestMapping("/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final INotificationService notificationService;

    /**
     * 分页查询通知列表
     */
    @GetMapping("/list")
    public Result<PageResult<NotificationVO>> getNotificationList(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer readStatus,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            return Result.success(notificationService.getNotificationPage(userId, type, readStatus, page, size));
        } catch (Exception e) {
            log.error("查询通知列表失败", e);
            return Result.error("查询通知列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取未读数量（按类型统计）
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> getUnreadCount() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            return Result.success(notificationService.getUnreadCountByType(userId));
        } catch (Exception e) {
            log.error("获取未读数量失败", e);
            return Result.error("获取未读数量失败: " + e.getMessage());
        }
    }

    /**
     * 标记单条通知已读
     */
    @PutMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            notificationService.markAsRead(id, userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("标记已读失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 批量标记已读
     */
    @PutMapping("/batch-read")
    public Result<Void> batchMarkAsRead(@RequestBody List<Long> ids) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            notificationService.batchMarkAsRead(ids, userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("批量标记已读失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 全部标记已读
     */
    @PutMapping("/read-all")
    public Result<Void> markAllAsRead() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            notificationService.markAllAsRead(userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("全部标记已读失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }
}
