package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.PerformanceMonitorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 性能监控控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-30
 */
@Slf4j
@RestController
@RequestMapping("/performance")
@RequiredArgsConstructor
public class PerformanceController {

    private final PerformanceMonitorService performanceMonitorService;

    /**
     * 获取性能统计信息
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getPerformanceStats() {
        try {
            Map<String, Object> stats = performanceMonitorService.getPerformanceStats();
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取性能统计信息失败", e);
            return Result.error("获取性能统计信息失败");
        }
    }

    /**
     * 获取系统健康状态
     */
    @GetMapping("/health")
    public Result<Map<String, Object>> getHealthStatus() {
        try {
            Map<String, Object> health = performanceMonitorService.getHealthStatus();
            return Result.success(health);
        } catch (Exception e) {
            log.error("获取系统健康状态失败", e);
            return Result.error("获取系统健康状态失败");
        }
    }

    /**
     * 重置性能统计
     */
    @GetMapping("/reset")
    public Result<String> resetStats() {
        try {
            performanceMonitorService.resetStats();
            return Result.success("性能统计数据已重置");
        } catch (Exception e) {
            log.error("重置性能统计失败", e);
            return Result.error("重置性能统计失败");
        }
    }
}