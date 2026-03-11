package com.mallmanagesystem.scheduler;

import com.mallmanagesystem.service.IContractPaymentPlanService;
import com.mallmanagesystem.service.IDashboardService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.impl.ScheduledNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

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

    /**
     * 每日零点刷新工作台数据并发送定时通知
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void dailyRefresh() {
        log.info("=== 工作台每日定时任务开始 ===");
        try {
            dashboardService.refreshDashboardCache();
            log.info("工作台缓存刷新完成");
        } catch (Exception e) {
            log.error("工作台缓存刷新失败", e);
        }

        try {
            scheduledNotificationService.executeScheduledNotifications();
        } catch (Exception e) {
            log.error("定时通知检测失败", e);
        }

        // 归档已到期且有续签合同的原合同
        try {
            int archived = merchantContractService.archiveExpiredParentContracts();
            if (archived > 0) {
                log.info("定时归档到期原合同完成，归档数量: {}", archived);
            }
        } catch (Exception e) {
            log.error("定时归档到期原合同失败", e);
        }

        // 激活待生效的续签合同，并生成首期账单
        try {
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
        } catch (Exception e) {
            log.error("定时激活待生效续签合同失败", e);
        }

        log.info("=== 工作台每日定时任务完成 ===");
    }
}
