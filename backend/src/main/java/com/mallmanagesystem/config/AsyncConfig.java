package com.mallmanagesystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务配置类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Value("${audit.async-executor.core-pool-size:2}")
    private int auditCorePoolSize;

    @Value("${audit.async-executor.max-pool-size:5}")
    private int auditMaxPoolSize;

    @Value("${audit.async-executor.queue-capacity:100}")
    private int auditQueueCapacity;

    @Value("${audit.async-executor.thread-name-prefix:audit-log-}")
    private String auditThreadNamePrefix;

    @Value("${notification.async-executor.core-pool-size:4}")
    private int notifyCorePoolSize;

    @Value("${notification.async-executor.max-pool-size:10}")
    private int notifyMaxPoolSize;

    @Value("${notification.async-executor.queue-capacity:500}")
    private int notifyQueueCapacity;

    @Value("${notification.async-executor.thread-name-prefix:notification-}")
    private String notifyThreadNamePrefix;

    /**
     * 审计日志异步线程池
     * <p>
     * 标记为 @Primary：当存在多个 Executor bean 时，未显式指定 executor 名称的 @Async
     * 方法将默认使用此 executor，保持引入 notificationExecutor 之前的行为不变。
     * </p>
     */
    @Primary
    @Bean("auditLogExecutor")
    public Executor auditLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 核心线程数
        executor.setCorePoolSize(auditCorePoolSize);
        // 最大线程数
        executor.setMaxPoolSize(auditMaxPoolSize);
        // 队列容量
        executor.setQueueCapacity(auditQueueCapacity);
        // 线程名称前缀
        executor.setThreadNamePrefix(auditThreadNamePrefix);
        // 拒绝策略：由调用线程处理
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 等待所有任务结束后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 等待时间
        executor.setAwaitTerminationSeconds(60);

        executor.initialize();
        return executor;
    }

    /**
     * 通知异步线程池
     * <p>
     * 独立于审计日志线程池，避免通知事件处理与审计日志争抢线程。
     * 默认 core=4/max=10/queue=500，可通过 notification.async-executor.* 配置覆盖。
     * </p>
     */
    @Bean("notificationExecutor")
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(notifyCorePoolSize);
        executor.setMaxPoolSize(notifyMaxPoolSize);
        executor.setQueueCapacity(notifyQueueCapacity);
        executor.setThreadNamePrefix(notifyThreadNamePrefix);
        // 队列满时由调用线程兜底执行，保证通知不丢
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);

        executor.initialize();
        return executor;
    }
}
