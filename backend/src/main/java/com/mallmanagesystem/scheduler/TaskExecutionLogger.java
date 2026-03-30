package com.mallmanagesystem.scheduler;

import com.mallmanagesystem.service.ISysJobLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 定时任务执行日志记录工具
 * <p>
 * 包裹任务执行逻辑，自动记录执行结果到 sys_job_log 表。
 * </p>
 *
 * <pre>
 * taskExecutionLogger.executeAndLog("工作台缓存刷新", "DEFAULT", "0 0 0 * * ?", () -&gt; {
 *     dashboardService.refreshDashboardCache();
 * });
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskExecutionLogger {

    private final ISysJobLogService jobLogService;

    /** 执行状态：成功 */
    private static final int STATUS_SUCCESS = 0;
    /** 执行状态：失败 */
    private static final int STATUS_FAIL = 1;

    /**
     * 包裹执行任务并记录日志
     *
     * @param taskName  任务名称
     * @param taskGroup 任务分组
     * @param cronExpr  Cron 表达式
     * @param task      要执行的任务逻辑
     */
    public void executeAndLog(String taskName, String taskGroup, String cronExpr, Runnable task) {
        long startMs = System.currentTimeMillis();
        log.info("[定时任务] 开始执行: {}", taskName);

        try {
            task.run();
            long duration = System.currentTimeMillis() - startMs;
            log.info("[定时任务] 执行成功: {}, 耗时: {}ms", taskName, duration);
            jobLogService.recordLogAsync(taskName, taskGroup, cronExpr,
                    STATUS_SUCCESS, duration, "执行成功", null);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startMs;
            log.error("[定时任务] 执行失败: {}, 耗时: {}ms", taskName, duration, e);
            String errorMsg = truncate(e.getMessage(), 2000);
            jobLogService.recordLogAsync(taskName, taskGroup, cronExpr,
                    STATUS_FAIL, duration, "执行失败: " + truncate(e.getMessage(), 200), errorMsg);
        }
    }

    /**
     * 包裹执行任务并记录日志（带结果摘要）
     *
     * @param taskName   任务名称
     * @param taskGroup  任务分组
     * @param cronExpr   Cron 表达式
     * @param task       要执行的任务逻辑
     * @param resultSupplier 成功后的结果摘要
     */
    public void executeAndLog(String taskName, String taskGroup, String cronExpr,
                              Runnable task, ResultSupplier resultSupplier) {
        long startMs = System.currentTimeMillis();
        log.info("[定时任务] 开始执行: {}", taskName);

        try {
            task.run();
            long duration = System.currentTimeMillis() - startMs;
            String resultMsg = resultSupplier != null ? resultSupplier.get() : "执行成功";
            log.info("[定时任务] 执行成功: {}, 耗时: {}ms, 结果: {}", taskName, duration, resultMsg);
            jobLogService.recordLogAsync(taskName, taskGroup, cronExpr,
                    STATUS_SUCCESS, duration, resultMsg, null);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startMs;
            log.error("[定时任务] 执行失败: {}, 耗时: {}ms", taskName, duration, e);
            String errorMsg = truncate(e.getMessage(), 2000);
            jobLogService.recordLogAsync(taskName, taskGroup, cronExpr,
                    STATUS_FAIL, duration, "执行失败: " + truncate(e.getMessage(), 200), errorMsg);
        }
    }

    private String truncate(String str, int maxLen) {
        if (str == null) return null;
        return str.length() > maxLen ? str.substring(0, maxLen) : str;
    }

    /**
     * 结果摘要函数式接口
     */
    @FunctionalInterface
    public interface ResultSupplier {
        String get();
    }
}
