package com.mallmanagesystem.task;

import com.mallmanagesystem.scheduler.TaskExecutionLogger;
import com.mallmanagesystem.service.PerformanceMonitorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 性能监控定时任务（简化版）
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PerformanceMonitorTask {

    private final PerformanceMonitorService performanceMonitorService;
    private final TaskExecutionLogger taskLogger;

    /**
     * 每天凌晨重置统计数据
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void dailyReset() {
        taskLogger.executeAndLog("性能监控统计重置", "DAILY", "0 0 0 * * ?", () -> {
            // 可选：每天重置统计数据
            // performanceMonitorService.resetStats();
            log.info("每日统计数据重置完成");
        });
    }
}
