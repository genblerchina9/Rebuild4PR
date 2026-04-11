package com.mallmanagesystem.scheduler;

import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.mapper.AssetMergeOrderMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.mapper.SysNotificationMapper;
import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IDashboardService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.impl.AssetChangeExecutor;
import com.mallmanagesystem.service.impl.ScheduledNotificationService;
import com.mallmanagesystem.service.IUserService;
import com.mallmanagesystem.entity.SysUser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.time.LocalDateTime;

/**
 * 工作台定时任务
 * 每日零点刷新工作台缓存数据并执行定时通知检测
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DashboardScheduler {

    private final IDashboardService dashboardService;
    private final ScheduledNotificationService scheduledNotificationService;
    private final IMerchantContractService merchantContractService;
    private final IContractPaymentPlanService paymentPlanService;
    private final TaskExecutionLogger taskLogger;
    private final IUserService userService;
    private final SysNotificationMapper notificationMapper;
    private final AssetChangeExecutor assetChangeExecutor;
    private final AssetSplitOrderMapper splitOrderMapper;
    private final AssetMergeOrderMapper mergeOrderMapper;

    private static final String CRON_DAILY = "0 0 0 * * ?";
    private static final String GROUP_DAILY = "DAILY";

    /** 已读通知归档保留天数：超过此天数的已读通知将被物理删除 */
    private static final int NOTIFICATION_ARCHIVE_DAYS = 90;

    /**
     * 每日零点刷新工作台数据并发送定时通知
     */
    @Scheduled(cron = CRON_DAILY)
    public void dailyRefresh() {
        log.info("=== 工作台每日定时任务开始 ===");

        // 1. 工作台缓存刷新
        taskLogger.executeAndLog("工作台缓存刷新", GROUP_DAILY, CRON_DAILY, () -> {
            dashboardService.refreshDashboardCache();
        });

        // 2. 定时通知检测
        taskLogger.executeAndLog("定时通知检测", GROUP_DAILY, CRON_DAILY, () -> {
            scheduledNotificationService.executeScheduledNotifications();
        });

        // 3. 归档已到期且有续签合同的原合同
        taskLogger.executeAndLog("到期原合同归档", GROUP_DAILY, CRON_DAILY, () -> {
            int archived = merchantContractService.archiveExpiredParentContracts();
            if (archived > 0) {
                log.info("定时归档到期原合同完成，归档数量: {}", archived);
            }
        });

        // 4. 激活待生效的续签合同，并生成首期账单
        taskLogger.executeAndLog("续签合同激活及账单生成", GROUP_DAILY, CRON_DAILY, () -> {
            List<Long> activatedIds = merchantContractService.activatePendingEffectiveRenewals();
            for (Long contractId : activatedIds) {
                try {
                    paymentPlanService.generateFirstPeriodPlan(contractId);
                    log.info("待生效续签合同激活，首期账单生成成功, contractId={}", contractId);
                } catch (Exception e) {
                    log.error("待生效续签合同激活后首期账单生成失败, contractId={}", contractId, e);
                }
            }
            if (!activatedIds.isEmpty()) {
                log.info("定时激活待生效续签合同完成，激活数量: {}", activatedIds.size());
            }
        });

        // 5. 资产拆分合并定时生效
        taskLogger.executeAndLog("资产拆分合并定时生效", GROUP_DAILY, CRON_DAILY, () -> {
            LocalDate today = LocalDate.now();

            List<AssetSplitOrder> splitOrders = splitOrderMapper.selectEffectiveOrders(today);
            for (AssetSplitOrder order : splitOrders) {
                try {
                    assetChangeExecutor.executeSplitOrder(order.getId());
                    log.info("定时执行拆分单成功: {}", order.getOrderNo());
                } catch (Exception e) {
                    log.error("定时执行拆分单失败: {}, error={}", order.getOrderNo(), e.getMessage(), e);
                }
            }

            List<AssetMergeOrder> mergeOrders = mergeOrderMapper.selectEffectiveOrders(today);
            for (AssetMergeOrder order : mergeOrders) {
                try {
                    assetChangeExecutor.executeMergeOrder(order.getId());
                    log.info("定时执行合并单成功: {}", order.getOrderNo());
                } catch (Exception e) {
                    log.error("定时执行合并单失败: {}, error={}", order.getOrderNo(), e.getMessage(), e);
                }
            }
        });

        // 6. 归档已读通知（物理删除超过保留天数的已读条目）
        taskLogger.executeAndLog("已读通知归档", GROUP_DAILY, CRON_DAILY, () -> {
            try {
                int deleted = notificationMapper.deleteArchivedReadNotifications(NOTIFICATION_ARCHIVE_DAYS);
                if (deleted > 0) {
                    log.info("通知归档完成，删除超过 {} 天的已读通知 {} 条", NOTIFICATION_ARCHIVE_DAYS, deleted);
                }
            } catch (Exception e) {
                log.error("通知归档失败", e);
            }
        });

        log.info("=== 工作台每日定时任务完成 ===");
    }

    /**
     * 每天凌晨1点检查过期账号，自动禁用
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void disableExpiredAccounts() {
        log.info("=== 开始检查过期账号 ===");
        try {
            LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUser::getStatus, 1)
                   .isNotNull(SysUser::getExpireTime)
                   .le(SysUser::getExpireTime, LocalDateTime.now());
            List<SysUser> expiredUsers = userService.list(wrapper);
            if (!expiredUsers.isEmpty()) {
                for (SysUser user : expiredUsers) {
                    SysUser update = new SysUser();
                    update.setId(user.getId());
                    update.setStatus(0);
                    userService.updateById(update);
                    log.info("账号已过期自动禁用: userId={}, username={}, expireTime={}",
                            user.getId(), user.getUsername(), user.getExpireTime());
                }
                log.info("过期账号禁用完成，共处理 {} 个账号", expiredUsers.size());
            } else {
                log.info("无过期账号需要处理");
            }
        } catch (Exception e) {
            log.error("检查过期账号异常", e);
        }
    }
}
