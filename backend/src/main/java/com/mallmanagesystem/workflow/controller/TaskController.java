package com.mallmanagesystem.workflow.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.security.LoginUser;
import com.mallmanagesystem.workflow.dto.TaskCompleteDTO;
import com.mallmanagesystem.workflow.dto.TaskQueryDTO;
import com.mallmanagesystem.workflow.dto.TaskTransferDTO;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.service.IWfTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 任务管理控制器
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/workflow/task")
@RequiredArgsConstructor
@Validated
public class TaskController {

    private final IWfTaskService taskService;

    /**
     * 分页查询我的待办任务
     */
    @GetMapping("/todo")
    @PreAuthorize("hasAuthority('workflow:task:list')")
    public Result<PageResult<WfTask>> getMyTodoPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword) {
        try {
            Long userId = getCurrentUserId();
            TaskQueryDTO query = new TaskQueryDTO();
            query.setPage(page);
            query.setSize(size);
            query.setKeyword(keyword);

            PageResult<WfTask> result = taskService.getMyTodoPage(userId, query);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询我的待办任务失败", e);
            return Result.error("查询待办任务失败");
        }
    }

    /**
     * 分页查询我的已办任务
     */
    @GetMapping("/done")
    @PreAuthorize("hasAuthority('workflow:task:list')")
    public Result<PageResult<WfTask>> getMyDonePage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword) {
        try {
            Long userId = getCurrentUserId();
            TaskQueryDTO query = new TaskQueryDTO();
            query.setPage(page);
            query.setSize(size);
            query.setKeyword(keyword);

            PageResult<WfTask> result = taskService.getMyDonePage(userId, query);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询我的已办任务失败", e);
            return Result.error("查询已办任务失败");
        }
    }

    /**
     * 根据ID获取任务详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('workflow:task:query')")
    public Result<WfTask> getTaskById(@PathVariable @NotNull Long id) {
        try {
            WfTask task = taskService.getTaskById(id);
            return Result.success(task);
        } catch (Exception e) {
            log.error("根据ID获取任务详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 签收任务
     */
    @PostMapping("/{id}/claim")
    @PreAuthorize("hasAuthority('workflow:task:claim')")
    @Log(module = "工作流任务", function = "签收任务", description = "签收任务", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> claimTask(@PathVariable @NotNull Long id) {
        try {
            Long userId = getCurrentUserId();
            boolean result = taskService.claimTask(id, userId);
            if (result) {
                return Result.success();
            } else {
                return Result.error("签收任务失败");
            }
        } catch (Exception e) {
            log.error("签收任务失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 完成任务
     */
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('workflow:task:complete')")
    @Log(module = "工作流任务", function = "完成任务", description = "完成审批任务", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> completeTask(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody TaskCompleteDTO dto) {
        try {
            dto.setTaskId(id);
            boolean result = taskService.completeTask(dto);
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

    /**
     * 转办任务
     */
    @PostMapping("/{id}/transfer")
    @PreAuthorize("hasAuthority('workflow:task:transfer')")
    @Log(module = "工作流任务", function = "转办任务", description = "转办任务", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> transferTask(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody TaskTransferDTO dto) {
        try {
            dto.setTaskId(id);
            boolean result = taskService.transferTask(dto);
            if (result) {
                return Result.success();
            } else {
                return Result.error("转办任务失败");
            }
        } catch (Exception e) {
            log.error("转办任务失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 委托任务
     */
    @PostMapping("/{id}/delegate")
    @PreAuthorize("hasAuthority('workflow:task:delegate')")
    @Log(module = "工作流任务", function = "委托任务", description = "委托任务", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> delegateTask(
            @PathVariable @NotNull Long id,
            @Valid @RequestBody TaskTransferDTO dto) {
        try {
            dto.setTaskId(id);
            boolean result = taskService.delegateTask(dto);
            if (result) {
                return Result.success();
            } else {
                return Result.error("委托任务失败");
            }
        } catch (Exception e) {
            log.error("委托任务失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 退回任务到发起人
     */
    @PostMapping("/{id}/return")
    @PreAuthorize("hasAuthority('workflow:task:complete')")
    @Log(module = "工作流任务", function = "退回任务", description = "退回任务到发起人", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> returnToInitiator(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String comment) {
        try {
            boolean result = taskService.returnToInitiator(id, comment);
            if (result) {
                return Result.success();
            } else {
                return Result.error("退回任务失败");
            }
        } catch (Exception e) {
            log.error("退回任务失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取流程实例的任务列表
     */
    @GetMapping("/process/{processInstanceId}")
    @PreAuthorize("hasAuthority('workflow:task:list')")
    public Result<List<WfTask>> getTasksByProcessInstanceId(@PathVariable @NotNull Long processInstanceId) {
        try {
            List<WfTask> tasks = taskService.getTasksByProcessInstanceId(processInstanceId);
            return Result.success(tasks);
        } catch (Exception e) {
            log.error("获取流程实例的任务列表失败, processInstanceId: {}", processInstanceId, e);
            return Result.error("获取任务列表失败");
        }
    }

    /**
     * 查询当前用户在指定业务上的待办任务ID
     */
    @GetMapping("/todo/by-business")
    @PreAuthorize("hasAuthority('workflow:task:list')")
    public Result<Long> getMyTodoByBusiness(
            @RequestParam String businessType,
            @RequestParam Long businessId) {
        try {
            Long userId = getCurrentUserId();
            Long taskId = taskService.getMyTodoTaskIdByBusiness(userId, businessType, businessId);
            return Result.success(taskId);
        } catch (Exception e) {
            log.error("查询业务待办任务失败, businessType={}, businessId={}", businessType, businessId, e);
            return Result.error("查询失败");
        }
    }

    /**
     * 统计我的待办任务数量
     */
    @GetMapping("/todo/count")
    @PreAuthorize("hasAuthority('workflow:task:list')")
    public Result<Integer> countTodo() {
        try {
            Long userId = getCurrentUserId();
            int count = taskService.countTodoByUser(userId);
            return Result.success(count);
        } catch (Exception e) {
            log.error("统计我的待办任务数量失败", e);
            return Result.error("统计失败");
        }
    }

    /**
     * 按业务类型统计待办任务数量
     */
    @GetMapping("/todo/count-by-type")
    @PreAuthorize("hasAuthority('workflow:task:list')")
    public Result<Map<String, Object>> countTodoByBusinessType() {
        try {
            Long userId = getCurrentUserId();
            Map<String, Object> result = taskService.countTodoByBusinessType(userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("按业务类型统计待办任务数量失败", e);
            return Result.error("统计失败");
        }
    }

    private Long getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getUserId();
                }
            }
        } catch (Exception e) {
            log.warn("获取当前用户ID失败", e);
        }
        return 1L;
    }
}
