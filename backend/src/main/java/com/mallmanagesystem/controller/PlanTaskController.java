package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanTask;
import com.mallmanagesystem.service.IPlanTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/plan/task")
@RequiredArgsConstructor
@Validated
public class PlanTaskController {

    private final IPlanTaskService planTaskService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('plan:task:list')")
    public Result<PageResult<PlanTask>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String taskStatus,
            @RequestParam(required = false) Long quarterlyPlanId,
            @RequestParam(required = false) Long annualPlanId,
            @RequestParam(required = false) String assignedTo) {
        return Result.success(planTaskService.getTaskPage(page, size, department, taskStatus, quarterlyPlanId, annualPlanId, assignedTo));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:task:query')")
    public Result<PlanTask> getById(@PathVariable @NotNull Long id) {
        return Result.success(planTaskService.getTaskById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('plan:task:create')")
    @Log(module = "计划管理", function = "创建任务", description = "创建执行任务",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody PlanTask task) {
        return planTaskService.createTask(task) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('plan:task:update')")
    @Log(module = "计划管理", function = "修改任务", description = "修改执行任务",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody PlanTask task) {
        return planTaskService.updateTask(task) ? Result.success() : Result.error("修改失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:task:delete')")
    @Log(module = "计划管理", function = "删除任务", description = "删除执行任务",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        return planTaskService.deleteTask(id) ? Result.success() : Result.error("删除失败");
    }

    @PutMapping("/{id}/start")
    @PreAuthorize("hasAuthority('plan:task:update')")
    @Log(module = "计划管理", function = "开始任务", description = "开始执行任务",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> start(@PathVariable @NotNull Long id) {
        return planTaskService.startTask(id) ? Result.success() : Result.error("操作失败");
    }

    @PutMapping("/{id}/progress")
    @PreAuthorize("hasAuthority('plan:task:update')")
    @Log(module = "计划管理", function = "更新进度", description = "更新任务进度",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateProgress(@PathVariable @NotNull Long id,
                                        @RequestParam Integer progress,
                                        @RequestParam(required = false) BigDecimal actualValue) {
        return planTaskService.updateProgress(id, progress, actualValue) ? Result.success() : Result.error("更新失败");
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('plan:task:update')")
    @Log(module = "计划管理", function = "完成任务", description = "完成执行任务",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> complete(@PathVariable @NotNull Long id,
                                  @RequestParam(required = false) String actualResults) {
        return planTaskService.completeTask(id, actualResults) ? Result.success() : Result.error("操作失败");
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('plan:task:update')")
    @Log(module = "计划管理", function = "取消任务", description = "取消执行任务",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable @NotNull Long id) {
        return planTaskService.cancelTask(id) ? Result.success() : Result.error("操作失败");
    }

    @GetMapping("/my-tasks")
    @PreAuthorize("hasAuthority('plan:task:list')")
    public Result<List<PlanTask>> getMyTasks() {
        return Result.success(planTaskService.getMyTasks(null));
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('plan:task:list')")
    public Result<Map<String, Object>> getStatistics(@RequestParam(required = false) Long annualPlanId) {
        return Result.success(planTaskService.getTaskStatistics(annualPlanId));
    }
}
