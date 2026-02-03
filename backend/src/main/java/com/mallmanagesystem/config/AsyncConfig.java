package com.mallmanagesystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
    private int corePoolSize;

    @Value("${audit.async-executor.max-pool-size:5}")
    private int maxPoolSize;

    @Value("${audit.async-executor.queue-capacity:100}")
    private int queueCapacity;

    @Value("${audit.async-executor.thread-name-prefix:audit-log-}")
    private String threadNamePrefix;

    /**
     * 审计日志异步线程池
     */
    @Bean("auditLogExecutor")
    public Executor auditLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 核心线程数
        executor.setCorePoolSize(corePoolSize);
        // 最大线程数
        executor.setMaxPoolSize(maxPoolSize);
        // 队列容量
        executor.setQueueCapacity(queueCapacity);
        // 线程名称前缀
        executor.setThreadNamePrefix(threadNamePrefix);
        // 拒绝策略：由调用线程处理
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 等待所有任务结束后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 等待时间
        executor.setAwaitTerminationSeconds(60);

        executor.initialize();
        return executor;
    }
}
