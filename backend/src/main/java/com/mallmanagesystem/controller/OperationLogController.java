package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.RequirePermission;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysOperationLog;
import com.mallmanagesystem.service.IOperationLogService;
import com.mallmanagesystem.util.PermissionUtils;
// import com.mallmanagesystem.util.ExcelUtils; // 临时禁用，待后续修复
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 操作日志Controller
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Slf4j
@RestController
@RequestMapping("/operation-log")
@RequiredArgsConstructor
public class OperationLogController {

    private final IOperationLogService operationLogService;

    /**
     * 分页查询操作日志
     */
    @GetMapping("/page")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Map<String, Object>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                          @RequestParam(defaultValue = "10") Integer pageSize,
                                          @RequestParam(required = false) String username,
                                          @RequestParam(required = false) String operationType,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String moduleName,
                                          @RequestParam(required = false) String functionName,
                                          @RequestParam(required = false) Integer status,
                                          @RequestParam(required = false) Integer businessType,
                                          @RequestParam(required = false) String operationIp,
                                          @RequestParam(required = false) String beginTime,
                                          @RequestParam(required = false) String endTime) {
        try {
            Map<String, Object> params = new HashMap<>();
            params.put("pageNum", pageNum);
            params.put("pageSize", pageSize);
            params.put("username", username);
            params.put("operationType", operationType);
            params.put("keyword", keyword);
            params.put("moduleName", moduleName);
            params.put("functionName", functionName);
            params.put("status", status);
            params.put("businessType", businessType);
            params.put("operationIp", operationIp);
            if (beginTime != null && !beginTime.isEmpty()) {
                params.put("beginTime", LocalDateTime.parse(beginTime.replace(" ", "T")));
            }
            if (endTime != null && !endTime.isEmpty()) {
                params.put("endTime", LocalDateTime.parse(endTime.replace(" ", "T")));
            }

            Map<String, Object> result = operationLogService.queryLogPage(params);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询操作日志失败", e);
            return Result.error("查询操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 根据ID查询操作日志详情
     */
    @GetMapping("/{logId}")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:query"})
    @PreAuthorize("hasAuthority('system:log:query')")
    public Result<SysOperationLog> getById(@PathVariable Long logId) {
        try {
            SysOperationLog log = operationLogService.getLogById(logId);
            if (log != null) {
                return Result.success(log);
            } else {
                return Result.error("操作日志不存在");
            }
        } catch (Exception e) {
            log.error("查询操作日志详情失败，日志ID：{}", logId, e);
            return Result.error("查询操作日志详情失败：" + e.getMessage());
        }
    }

    /**
     * 统计操作日志
     */
    @GetMapping("/statistics")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> statistics() {
        try {
            Map<String, Object> statistics = operationLogService.statisticsLogs(new HashMap<>());
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("统计操作日志失败", e);
            return Result.error("统计操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 获取最近操作日志
     */
    @GetMapping("/recent")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<List<SysOperationLog>> getRecentLogs(@RequestParam(defaultValue = "10") Integer limit) {
        try {
            List<SysOperationLog> logs = operationLogService.getRecentLogs(limit);
            return Result.success(logs);
        } catch (Exception e) {
            log.error("获取最近操作日志失败", e);
            return Result.error("获取最近操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户操作统计
     */
    @GetMapping("/user-stats/{userId}")
    @RequirePermission(resource = "log", operation = "view", owner = true)
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> getUserStats(@PathVariable Long userId) {
        try {
            // 检查数据权限：只能查看自己的统计
            if (!PermissionUtils.canManageUser(userId) && !PermissionUtils.hasPermission("system:log:query")) {
                return Result.error("权限不足，无法查看其他用户的操作统计");
            }

            Map<String, Object> stats = operationLogService.getUserOperationStats(userId);
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取用户操作统计失败，用户ID：{}", userId, e);
            return Result.error("获取用户操作统计失败：" + e.getMessage());
        }
    }

    /**
     * 获取模块操作统计
     */
    @GetMapping("/module-stats/{moduleName}")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> getModuleStats(@PathVariable String moduleName) {
        try {
            Map<String, Object> stats = operationLogService.getModuleOperationStats(moduleName);
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取模块操作统计失败，模块名称：{}", moduleName, e);
            return Result.error("获取模块操作统计失败：" + e.getMessage());
        }
    }

    /**
     * 导出操作日志
     */
    @PostMapping("/export")
    @RequirePermission(resource = "log", operation = "export", permissions = {"system:log:export"}, system = true)
    @PreAuthorize("hasAuthority('system:log:export')")
    public void exportLogs(@RequestParam(required = false) String username,
                          @RequestParam(required = false) String moduleName,
                          @RequestParam(required = false) String functionName,
                          @RequestParam(required = false) Integer status,
                          @RequestParam(required = false) Integer businessType,
                          @RequestParam(required = false) String operationIp,
                          @RequestParam(required = false) LocalDateTime beginTime,
                          @RequestParam(required = false) LocalDateTime endTime,
                          HttpServletResponse response) {
        try {
            // 构建查询参数
            Map<String, Object> params = new HashMap<>();
            params.put("username", username);
            params.put("moduleName", moduleName);
            params.put("functionName", functionName);
            params.put("status", status);
            params.put("businessType", businessType);
            params.put("operationIp", operationIp);
            params.put("beginTime", beginTime);
            params.put("endTime", endTime);

            // 查询日志数据
            List<SysOperationLog> logs = operationLogService.exportLogs(params);

            // 生成文件名 (临时禁用)
            // String fileName = ExcelUtils.generateFileName("操作日志");
            String fileName = "操作日志_" + System.currentTimeMillis() + ".xlsx";

            log.info("导出操作日志，记录数量：{}，文件名：{}", logs.size(), fileName);

            // TODO: 临时禁用Excel导出功能，待ExcelUtils修复后恢复
            // ExcelUtils.exportExcelWithStyle(response, fileName, SysOperationLog.class, logs, "操作日志");

            // 临时响应：返回简单的JSON响应
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":200,\"message\":\"导出功能暂未启用，找到记录数：" + logs.size() + "\"}");

        } catch (Exception e) {
            log.error("导出操作日志失败", e);
            throw new RuntimeException("导出操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 清空操作日志
     */
    @DeleteMapping("/clean")
    @RequirePermission(resource = "log", operation = "delete", permissions = {"system:log:remove"}, admin = true)
    @PreAuthorize("hasAuthority('system:log:remove')")
    public Result<String> cleanLogs() {
        try {
            boolean result = operationLogService.cleanLogs();
            if (result) {
                log.warn("管理员清空了所有操作日志，操作人：{}", PermissionUtils.getCurrentUsername());
                return Result.success("清空操作日志成功");
            } else {
                return Result.error("清空操作日志失败");
            }
        } catch (Exception e) {
            log.error("清空操作日志失败", e);
            return Result.error("清空操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 根据条件删除操作日志
     */
    @DeleteMapping("/delete")
    @RequirePermission(resource = "log", operation = "delete", permissions = {"system:log:remove"}, system = true)
    @PreAuthorize("hasAuthority('system:log:remove')")
    public Result<String> deleteLogs(@RequestParam(required = false) LocalDateTime beginTime,
                                   @RequestParam(required = false) LocalDateTime endTime) {
        try {
            if (beginTime == null) {
                return Result.error("请指定开始时间");
            }

            Map<String, Object> params = new HashMap<>();
            params.put("beginTime", beginTime);
            params.put("endTime", endTime);

            int count = operationLogService.deleteLogsByCondition(params);
            log.info("管理员删除了历史操作日志，删除数量：{}，操作人：{}",
                    count, PermissionUtils.getCurrentUsername());

            return Result.success("成功删除 " + count + " 条操作日志");
        } catch (Exception e) {
            log.error("删除操作日志失败", e);
            return Result.error("删除操作日志失败：" + e.getMessage());
        }
    }

    /**
     * 查询操作趋势数据
     */
    @GetMapping("/trend")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> getOperationTrend(@RequestParam(required = false) LocalDateTime beginTime,
                                           @RequestParam(required = false) LocalDateTime endTime,
                                           @RequestParam(defaultValue = "day") String interval) {
        try {
            // 默认查询最近7天的数据
            if (beginTime == null) {
                beginTime = LocalDateTime.now().minusDays(7);
            }
            if (endTime == null) {
                endTime = LocalDateTime.now();
            }

            // 这里可以调用Mapper中定义的趋势查询方法
            // 简化处理，返回统计数据
            Map<String, Object> trend = new HashMap<>();
            trend.put("beginTime", beginTime);
            trend.put("endTime", endTime);
            trend.put("interval", interval);

            return Result.success(trend);
        } catch (Exception e) {
            log.error("查询操作趋势数据失败", e);
            return Result.error("查询操作趋势数据失败：" + e.getMessage());
        }
    }

    /**
     * 高级查询操作日志
     */
    @PostMapping("/advanced-query")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public PageResult<SysOperationLog> advancedQuery(@RequestBody Map<String, Object> params) {
        try {
            Map<String, Object> result = operationLogService.queryLogPage(params);

            return PageResult.of(
                (List<SysOperationLog>) result.get("rows"),
                (Long) result.get("total"),
                (Integer) result.get("pageSize"),
                (Integer) result.get("pageNum")
            );
        } catch (Exception e) {
            log.error("高级查询操作日志失败", e);
            return PageResult.empty();
        }
    }

    /**
     * 获取操作日志统计分析
     */
    @GetMapping("/analytics")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:analytics"})
    @PreAuthorize("hasAuthority('system:log:analytics')")
    public Result<Object> getAnalytics(@RequestParam(required = false) LocalDateTime beginTime,
                                             @RequestParam(required = false) LocalDateTime endTime) {
        try {
            Map<String, Object> analytics = new HashMap<>();

            // 基础统计
            Map<String, Object> statistics = operationLogService.statisticsLogs(new HashMap<>());
            analytics.putAll(statistics);

            // 最近7天操作趋势
            if (beginTime == null) {
                beginTime = LocalDateTime.now().minusDays(7);
            }
            if (endTime == null) {
                endTime = LocalDateTime.now();
            }

            // 这里可以调用Mapper中的统计方法获取更详细的分析数据
            analytics.put("beginTime", beginTime);
            analytics.put("endTime", endTime);

            return Result.success(analytics);
        } catch (Exception e) {
            log.error("获取操作日志统计分析失败", e);
            return Result.error("获取操作日志统计分析失败：" + e.getMessage());
        }
    }

    /**
     * 获取热门操作统计
     */
    @GetMapping("/top-operations")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> getTopOperations(@RequestParam(defaultValue = "10") Integer limit) {
        try {
            // 这里应该调用Mapper中的查询方法
            // 暂时返回模拟数据
            Map<String, Object> result = new HashMap<>();
            result.put("message", "热门操作统计功能待实现");

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取热门操作统计失败", e);
            return Result.error("获取热门操作统计失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户操作排行
     */
    @GetMapping("/top-users")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> getTopUsers(@RequestParam(defaultValue = "10") Integer limit) {
        try {
            // 这里应该调用Mapper中的查询方法
            // 暂时返回模拟数据
            Map<String, Object> result = new HashMap<>();
            result.put("message", "用户操作排行功能待实现");

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取用户操作排行失败", e);
            return Result.error("获取用户操作排行失败：" + e.getMessage());
        }
    }

    /**
     * 获取业务类型分布
     */
    @GetMapping("/business-distribution")
    @RequirePermission(resource = "log", operation = "view", permissions = {"system:log:list"})
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<Object> getBusinessDistribution() {
        try {
            // 这里应该调用Mapper中的统计方法
            // 暂时返回模拟数据
            Map<String, Object> result = new HashMap<>();
            result.put("message", "业务类型分布功能待实现");

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取业务类型分布失败", e);
            return Result.error("获取业务类型分布失败：" + e.getMessage());
        }
    }

    /**
     * 测试操作日志记录
     */
    @PostMapping("/test-record")
    @RequirePermission(resource = "log", operation = "test")
    public Result<String> testRecordLog(@RequestParam String message) {
        try {
            Long currentUserId = PermissionUtils.getCurrentUserId();
            String currentUsername = PermissionUtils.getCurrentUsername();
            String operationIp = "127.0.0.1"; // 实际项目中应该从请求中获取

            operationLogService.recordSuccessLog(
                currentUserId,
                currentUsername,
                "TEST",
                "测试操作日志记录：" + message,
                "testRecordLog",
                "{\"message\":\"" + message + "\"}",
                "{\"success\":true}",
                operationIp,
                "系统管理",
                "操作日志",
                0
            );

            return Result.success("测试操作日志记录成功");
        } catch (Exception e) {
            log.error("测试操作日志记录失败", e);
            return Result.error("测试操作日志记录失败：" + e.getMessage());
        }
    }
}