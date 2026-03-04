package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.DashboardMapper;
import com.mallmanagesystem.mapper.SysNotificationMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.vo.TodoItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 定时通知服务
 * <p>
 * 由 DashboardScheduler 每日零点调用，检测逾期/到期业务项并发送通知。
 * 使用 SysNotificationMapper.countByBizAndType() 进行24小时去重，避免重复推送。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduledNotificationService {

    private final DashboardMapper dashboardMapper;
    private final SysNotificationMapper notificationMapper;
    private final NotificationHelper notificationHelper;

    private static final int EXPIRING_DAYS = 30;
    private static final int DEDUP_HOURS = 24;
    private static final int BATCH_SIZE = 200;

    /**
     * 执行定时通知检测
     */
    public void executeScheduledNotifications() {
        log.info("=== 定时通知检测开始 ===");
        int totalSent = 0;

        totalSent += checkOverdueContracts();
        totalSent += checkExpiringContracts();
        totalSent += checkOverdueBills();
        totalSent += checkExpiringIntentions();
        totalSent += checkOverdueRenovations();

        log.info("=== 定时通知检测完成，共发送 {} 条通知 ===", totalSent);
    }

    private int checkOverdueContracts() {
        int sent = 0;
        try {
            List<TodoItemVO> items = dashboardMapper.selectOverdueContracts(0, BATCH_SIZE);
            for (TodoItemVO item : items) {
                if (isDuplicate("CONTRACT", item.getBizId(), "SYSTEM")) {
                    continue;
                }
                notificationHelper.notify("OVERDUE_CONTRACT", item.getBizId(), item.getTitle());
                sent++;
            }
            log.info("逾期合同通知: 检测到 {} 条, 发送 {} 条", items.size(), sent);
        } catch (Exception e) {
            log.error("检测逾期合同通知失败", e);
        }
        return sent;
    }

    private int checkExpiringContracts() {
        int sent = 0;
        try {
            List<TodoItemVO> items = dashboardMapper.selectExpiringContracts(EXPIRING_DAYS, 0, BATCH_SIZE);
            for (TodoItemVO item : items) {
                if (isDuplicate("CONTRACT", item.getBizId(), "SYSTEM")) {
                    continue;
                }
                notificationHelper.notify("EXPIRING_CONTRACT", item.getBizId(), item.getTitle());
                sent++;
            }
            log.info("即将到期合同通知: 检测到 {} 条, 发送 {} 条", items.size(), sent);
        } catch (Exception e) {
            log.error("检测即将到期合同通知失败", e);
        }
        return sent;
    }

    private int checkOverdueBills() {
        int sent = 0;
        try {
            List<TodoItemVO> items = dashboardMapper.selectOverdueBills(0, BATCH_SIZE);
            for (TodoItemVO item : items) {
                if (isDuplicate("BILLING", item.getBizId(), "SYSTEM")) {
                    continue;
                }
                notificationHelper.notify("OVERDUE_BILL", item.getBizId(), item.getTitle());
                sent++;
            }
            log.info("逾期账单通知: 检测到 {} 条, 发送 {} 条", items.size(), sent);
        } catch (Exception e) {
            log.error("检测逾期账单通知失败", e);
        }
        return sent;
    }

    private int checkExpiringIntentions() {
        int sent = 0;
        try {
            List<TodoItemVO> items = dashboardMapper.selectExpiringIntentions(EXPIRING_DAYS, 0, BATCH_SIZE);
            for (TodoItemVO item : items) {
                if (isDuplicate("INTENTION", item.getBizId(), "SYSTEM")) {
                    continue;
                }
                notificationHelper.notify("EXPIRING_INTENTION", item.getBizId(), item.getTitle());
                sent++;
            }
            log.info("即将到期意向通知: 检测到 {} 条, 发送 {} 条", items.size(), sent);
        } catch (Exception e) {
            log.error("检测即将到期意向通知失败", e);
        }
        return sent;
    }

    private int checkOverdueRenovations() {
        int sent = 0;
        try {
            List<TodoItemVO> items = dashboardMapper.selectOverdueRenovations(0, BATCH_SIZE);
            for (TodoItemVO item : items) {
                if (isDuplicate("RENOVATION", item.getBizId(), "SYSTEM")) {
                    continue;
                }
                notificationHelper.notify("OVERDUE_RENOVATION", item.getBizId(), item.getTitle());
                sent++;
            }
            log.info("逾期装修通知: 检测到 {} 条, 发送 {} 条", items.size(), sent);
        } catch (Exception e) {
            log.error("检测逾期装修通知失败", e);
        }
        return sent;
    }

    /**
     * 去重判断：24小时内是否已发送过同类通知
     */
    private boolean isDuplicate(String bizType, Long bizId, String type) {
        try {
            int count = notificationMapper.countByBizAndType(bizType, bizId, type, DEDUP_HOURS);
            return count > 0;
        } catch (Exception e) {
            log.warn("去重查询失败, bizType={}, bizId={}", bizType, bizId, e);
            return false;
        }
    }
}
