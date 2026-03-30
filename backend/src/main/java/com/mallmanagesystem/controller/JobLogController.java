package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.scheduler.DashboardScheduler;
import com.mallmanagesystem.service.ISysJobLogService;
import com.mallmanagesystem.util.PermissionUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时任务日志 Controller
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-29
 */
@Slf4j
@RestController
@RequestMapping("/job-log")
@RequiredArgsConstructor
public class JobLogController {

    private final ISysJobLogService jobLogService;
    private final DashboardScheduler dashboardScheduler;

    /**
     * 分页查询定时任务日志
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('system:job:list')")
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String taskName,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String beginTime,
            @RequestParam(required = false) String endTime) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("pageNum", pageNum);
            params.put("pageSize", pageSize);
            params.put("taskName", taskName);
            params.put("status", status);
            params.put("beginTime", beginTime);
            params.put("endTime", endTime);
            Map<String, Object> result = jobLogService.queryLogPage(params);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询定时任务日志失败", e);
            return Result.error("查询定时任务日志失败：" + e.getMessage());
        }
    }

    /**
     * 获取所有已注册的任务名称（下拉选项）
     * 优先返回静态注册列表，合并数据库中已有的任务名
     */
    @GetMapping("/tasks")
    @PreAuthorize("hasAuthority('system:job:list')")
    public Result<List<String>> getTaskNames() {
        try {
            // 静态注册的已知任务
            List<String> allNames = new ArrayList<>(Arrays.asList(
                    "工作台缓存刷新",
                    "定时通知检测",
                    "到期原合同归档",
                    "续签合同激活及账单生成",
                    "性能监控统计重置"
            ));
            // 合并数据库中历史执行过的任务名（可能有新增的任务）
            List<String> dbNames = jobLogService.getTaskNames();
            for (String name : dbNames) {
                if (!allNames.contains(name)) {
                    allNames.add(name);
                }
            }
            return Result.success(allNames);
        } catch (Exception e) {
            log.error("获取任务名称列表失败", e);
            return Result.error("获取任务名称列表失败：" + e.getMessage());
        }
    }

    /**
     * 清理历史日志（默认保留30天）
     */
    @DeleteMapping("/clean")
    @PreAuthorize("hasAuthority('system:job:remove')")
    @Log(module = "定时任务日志", function = "清理日志", description = "清理历史定时任务日志",
            businessType = Log.BusinessType.CLEAN, operationType = "CLEAN")
    public Result<String> cleanLogs(@RequestParam(defaultValue = "30") Integer retainDays) {
        try {
            int count = jobLogService.cleanLogs(retainDays);
            log.info("清理定时任务日志完成，清理数量: {}, 操作人: {}", count, PermissionUtils.getCurrentUsername());
            return Result.success("成功清理 " + count + " 条日志");
        } catch (Exception e) {
            log.error("清理定时任务日志失败", e);
            return Result.error("清理定时任务日志失败：" + e.getMessage());
        }
    }

    /**
     * 手动触发指定任务
     */
    @PostMapping("/trigger/{taskName}")
    @PreAuthorize("hasAuthority('system:job:trigger')")
    @Log(module = "定时任务日志", function = "手动触发任务", description = "手动触发定时任务",
            businessType = Log.BusinessType.OTHER, operationType = "OTHER")
    public Result<String> triggerTask(@PathVariable String taskName) {
        try {
            log.info("手动触发定时任务: {}, 操作人: {}", taskName, PermissionUtils.getCurrentUsername());
            // 异步触发，避免阻塞请求
            switch (taskName) {
                case "工作台缓存刷新":
                    dashboardScheduler.dailyRefresh();
                    return Result.success("任务已触发: " + taskName);
                default:
                    return Result.error("不支持的任务: " + taskName);
            }
        } catch (Exception e) {
            log.error("手动触发定时任务失败: {}", taskName, e);
            return Result.error("触发任务失败：" + e.getMessage());
        }
    }
}
