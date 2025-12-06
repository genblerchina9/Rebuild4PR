package com.mallmanagesystem.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 性能监控服务类（简化版）
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-30
 */
@Slf4j
@Service
public class PerformanceMonitorService {

    // 请求计数器
    private final Map<String, AtomicLong> requestCounters = new ConcurrentHashMap<>();

    // 响应时间统计
    private final Map<String, AtomicLong> responseTimeSum = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> responseTimeCount = new ConcurrentHashMap<>();

    // 错误计数器
    private final Map<String, AtomicLong> errorCounters = new ConcurrentHashMap<>();

    /**
     * 记录请求开始
     */
    public long recordRequestStart(String endpoint) {
        requestCounters.computeIfAbsent(endpoint, k -> new AtomicLong(0)).incrementAndGet();
        return System.currentTimeMillis();
    }

    /**
     * 记录请求完成
     */
    public void recordRequestEnd(String endpoint, long startTime, boolean isError) {
        long duration = System.currentTimeMillis() - startTime;

        // 记录响应时间
        responseTimeSum.computeIfAbsent(endpoint, k -> new AtomicLong(0)).addAndGet(duration);
        responseTimeCount.computeIfAbsent(endpoint, k -> new AtomicLong(0)).incrementAndGet();

        // 记录错误
        if (isError) {
            errorCounters.computeIfAbsent(endpoint, k -> new AtomicLong(0)).incrementAndGet();
        }

        // 如果响应时间过长，记录日志
        if (duration > 1000) {
            log.warn("慢请求检测：{} 耗时 {}ms", endpoint, duration);
        }
    }

    /**
     * 获取性能统计信息
     */
    public Map<String, Object> getPerformanceStats() {
        Map<String, Object> stats = new HashMap<>();

        // 请求统计
        Map<String, Object> requestStats = new HashMap<>();
        requestCounters.forEach((endpoint, count) -> {
            Map<String, Object> endpointStats = new HashMap<>();
            endpointStats.put("requestCount", count.get());

            // 计算平均响应时间
            AtomicLong sum = responseTimeSum.get(endpoint);
            AtomicLong countTime = responseTimeCount.get(endpoint);
            if (sum != null && countTime != null && countTime.get() > 0) {
                long avgTime = sum.get() / countTime.get();
                endpointStats.put("averageResponseTime", avgTime);
            }

            // 错误统计
            AtomicLong errors = errorCounters.get(endpoint);
            if (errors != null) {
                endpointStats.put("errorCount", errors.get());
                if (count.get() > 0) {
                    double errorRate = (double) errors.get() / count.get() * 100;
                    endpointStats.put("errorRate", Math.round(errorRate * 100.0) / 100.0);
                }
            }

            requestStats.put(endpoint, endpointStats);
        });

        stats.put("endpoints", requestStats);
        stats.put("generatedTime", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        return stats;
    }

    /**
     * 获取系统健康状态
     */
    public Map<String, Object> getHealthStatus() {
        Map<String, Object> health = new HashMap<>();

        long totalRequests = requestCounters.values().stream()
                .mapToLong(AtomicLong::get)
                .sum();

        long totalErrors = errorCounters.values().stream()
                .mapToLong(AtomicLong::get)
                .sum();

        double overallErrorRate = totalRequests > 0 ?
                (double) totalErrors / totalRequests * 100 : 0;

        // 计算平均响应时间
        long totalTime = responseTimeSum.values().stream()
                .mapToLong(AtomicLong::get)
                .sum();
        long totalCount = responseTimeCount.values().stream()
                .mapToLong(AtomicLong::get)
                .sum();
        long avgResponseTime = totalCount > 0 ? totalTime / totalCount : 0;

        health.put("totalRequests", totalRequests);
        health.put("totalErrors", totalErrors);
        health.put("overallErrorRate", Math.round(overallErrorRate * 100.0) / 100.0);
        health.put("averageResponseTime", avgResponseTime);
        health.put("status", getHealthStatus(overallErrorRate, avgResponseTime));
        health.put("checkTime", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        return health;
    }

    /**
     * 判断健康状态
     */
    private String getHealthStatus(double errorRate, long avgResponseTime) {
        if (errorRate > 10 || avgResponseTime > 3000) {
            return "UNHEALTHY";
        } else if (errorRate > 5 || avgResponseTime > 1000) {
            return "WARNING";
        } else {
            return "HEALTHY";
        }
    }

    /**
     * 重置统计数据
     */
    public void resetStats() {
        requestCounters.clear();
        responseTimeSum.clear();
        responseTimeCount.clear();
        errorCounters.clear();
        log.info("性能统计数据已重置");
    }
}