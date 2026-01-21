package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantTask;
import com.mallmanagesystem.service.IMerchantTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 招商任务管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/task")
@RequiredArgsConstructor
@Validated
public class MerchantTaskController {

    private final IMerchantTaskService merchantTaskService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<PageResult<MerchantTask>> getTaskPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String taskStatus,
            @RequestParam(required = false) String assignedTo) {
        try {
            PageResult<MerchantTask> result = merchantTaskService.getTaskPage(page, size, keyword, taskType, taskStatus, assignedTo);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询招商任务列表失败", e);
            return Result.error("查询招商任务列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getAllTasks() {
        try {
            List<MerchantTask> tasks = merchantTaskService.getAllTasks();
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("获取所有招商任务列表失败", e);
            return Result.error("获取招商任务列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:task:query')")
    public Result<MerchantTask> getTaskById(@PathVariable @NotNull Long id) {
        try {
            MerchantTask task = merchantTaskService.getTaskById(id);
            return Result.success(task);
        } catch (Exception e) {
            log.error("根据ID获取招商任务详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:task:create')")
    public Result<Void> createTask(@Valid @RequestBody MerchantTask task) {
        try {
            boolean result = merchantTaskService.createTask(task);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建招商任务失败");
            }
        } catch (Exception e) {
            log.error("创建招商任务失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:task:update')")
    public Result<Void> updateTask(@Valid @RequestBody MerchantTask task) {
        try {
            boolean result = merchantTaskService.updateTask(task);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新招商任务失败");
            }
        } catch (Exception e) {
            log.error("更新招商任务失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:task:delete')")
    public Result<Void> deleteTask(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantTaskService.deleteTask(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除招商任务失败");
            }
        } catch (Exception e) {
            log.error("删除招商任务失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:task:delete')")
    public Result<Void> deleteTasks(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantTaskService.deleteTasks(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除招商任务失败");
            }
        } catch (Exception e) {
            log.error("批量删除招商任务失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{taskStatus}")
    @PreAuthorize("hasAuthority('merchant:task:update')")
    public Result<Void> updateTaskStatus(
            @PathVariable @NotNull Long id,
            @PathVariable String taskStatus) {
        try {
            boolean result = merchantTaskService.updateTaskStatus(id, taskStatus);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新招商任务状态失败");
            }
        } catch (Exception e) {
            log.error("更新招商任务状态失败, id: {}, taskStatus: {}", id, taskStatus, e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/progress/{progress}")
    @PreAuthorize("hasAuthority('merchant:task:update')")
    public Result<Void> updateTaskProgress(
            @PathVariable @NotNull Long id,
            @PathVariable Integer progress) {
        try {
            boolean result = merchantTaskService.updateTaskProgress(id, progress);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新任务进度失败");
            }
        } catch (Exception e) {
            log.error("更新任务进度失败, id: {}, progress: {}", id, progress, e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('merchant:task:update')")
    public Result<Void> completeTask(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String actualResults) {
        try {
            boolean result = merchantTaskService.completeTask(id, actualResults);
            if (result) {
                return Result.success();
            } else {
                return Result.error("完成任务失败");
            }
        } catch (Exception e) {
            log.error("完成任务失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/plan/{planId}")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getTasksByPlanId(@PathVariable @NotNull Long planId) {
        try {
            List<MerchantTask> tasks = merchantTaskService.getTasksByPlanId(planId);
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("根据计划ID获取任务列表失败, planId: {}", planId, e);
            return Result.error("获取任务列表失败");
        }
    }

    @GetMapping("/status/{taskStatus}")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getTasksByStatus(@PathVariable String taskStatus) {
        try {
            List<MerchantTask> tasks = merchantTaskService.getTasksByStatus(taskStatus);
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("根据任务状态获取任务列表失败, taskStatus: {}", taskStatus, e);
            return Result.error("获取任务列表失败");
        }
    }

    @GetMapping("/assigned-to/{assignedTo}")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getTasksByAssignedTo(@PathVariable String assignedTo) {
        try {
            List<MerchantTask> tasks = merchantTaskService.getTasksByAssignedTo(assignedTo);
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("根据指派人获取任务列表失败, assignedTo: {}", assignedTo, e);
            return Result.error("获取任务列表失败");
        }
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getOverdueTasks() {
        try {
            List<MerchantTask> tasks = merchantTaskService.getOverdueTasks();
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("获取逾期任务列表失败", e);
            return Result.error("获取逾期任务列表失败");
        }
    }

    @GetMapping("/merchant/{merchantId}")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getTasksByMerchantId(@PathVariable @NotNull Long merchantId) {
        try {
            List<MerchantTask> tasks = merchantTaskService.getTasksByMerchantId(merchantId);
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("根据目标商户ID获取任务列表失败, merchantId: {}", merchantId, e);
            return Result.error("获取任务列表失败");
        }
    }

    @GetMapping("/asset")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<List<MerchantTask>> getTasksByAsset(
            @RequestParam @NotNull Long assetId,
            @RequestParam(required = false) String assetType) {
        try {
            List<MerchantTask> tasks = merchantTaskService.getTasksByAsset(assetId, assetType);
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("根据目标资产获取任务列表失败, assetId: {}, assetType: {}", assetId, assetType, e);
            return Result.error("获取任务列表失败");
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:task:list')")
    public Result<Map<String, Object>> getTaskStatistics() {
        try {
            Map<String, Object> statistics = merchantTaskService.getTaskStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取招商任务统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }
}
