package com.mallmanagesystem.workflow.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.security.LoginUser;
import com.mallmanagesystem.workflow.dto.ProcessProgressDTO;
import com.mallmanagesystem.workflow.dto.ProcessStartDTO;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.service.IWfApprovalRecordService;
import com.mallmanagesystem.workflow.service.IWfProcessInstanceService;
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
 * 流程实例管理控制器
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/workflow/instance")
@RequiredArgsConstructor
@Validated
public class ProcessInstanceController {

    private final IWfProcessInstanceService processInstanceService;
    private final IWfApprovalRecordService approvalRecordService;

    /**
     * 启动流程
     */
    @PostMapping("/start")
    @PreAuthorize("hasAuthority('workflow:instance:start')")
    public Result<Long> startProcess(@Valid @RequestBody ProcessStartDTO dto) {
        try {
            Long processInstanceId = processInstanceService.startProcess(dto);
            return Result.success(processInstanceId);
        } catch (Exception e) {
            log.error("启动流程失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 分页查询我发起的流程
     */
    @GetMapping("/my-initiated")
    @PreAuthorize("hasAuthority('workflow:instance:list')")
    public Result<PageResult<WfProcessInstance>> getMyInitiatedPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        try {
            Long userId = getCurrentUserId();
            PageResult<WfProcessInstance> result = processInstanceService.getMyInitiatedPage(
                    page, size, userId, status, keyword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询我发起的流程失败", e);
            return Result.error("查询流程列表失败");
        }
    }

    /**
     * 根据ID获取流程实例详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('workflow:instance:query')")
    public Result<WfProcessInstance> getProcessInstanceById(@PathVariable @NotNull Long id) {
        try {
            WfProcessInstance instance = processInstanceService.getProcessInstanceById(id);
            return Result.success(instance);
        } catch (Exception e) {
            log.error("根据ID获取流程实例详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取流程进度
     */
    @GetMapping("/{id}/progress")
    @PreAuthorize("hasAuthority('workflow:instance:query')")
    public Result<ProcessProgressDTO> getProcessProgress(@PathVariable @NotNull Long id) {
        try {
            ProcessProgressDTO progress = processInstanceService.getProcessProgress(id);
            return Result.success(progress);
        } catch (Exception e) {
            log.error("获取流程进度失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取审批记录
     */
    @GetMapping("/{id}/records")
    @PreAuthorize("hasAuthority('workflow:instance:query')")
    public Result<List<WfApprovalRecord>> getApprovalRecords(@PathVariable @NotNull Long id) {
        try {
            List<WfApprovalRecord> records = approvalRecordService.getByProcessInstanceId(id);
            return Result.success(records);
        } catch (Exception e) {
            log.error("获取审批记录失败, id: {}", id, e);
            return Result.error("获取审批记录失败");
        }
    }

    /**
     * 根据业务获取审批记录
     */
    @GetMapping("/records/business")
    @PreAuthorize("hasAuthority('workflow:instance:query')")
    public Result<List<WfApprovalRecord>> getApprovalRecordsByBusiness(
            @RequestParam String businessType,
            @RequestParam Long businessId) {
        try {
            List<WfApprovalRecord> records = approvalRecordService.getByBusiness(businessType, businessId);
            return Result.success(records);
        } catch (Exception e) {
            log.error("根据业务获取审批记录失败, businessType: {}, businessId: {}", businessType, businessId, e);
            return Result.error("获取审批记录失败");
        }
    }

    /**
     * 撤回流程
     */
    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasAuthority('workflow:instance:withdraw')")
    public Result<Void> withdrawProcess(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String reason) {
        try {
            boolean result = processInstanceService.withdrawProcess(id, reason);
            if (result) {
                return Result.success();
            } else {
                return Result.error("撤回流程失败");
            }
        } catch (Exception e) {
            log.error("撤回流程失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 终止流程
     */
    @PostMapping("/{id}/terminate")
    @PreAuthorize("hasAuthority('workflow:instance:terminate')")
    public Result<Void> terminateProcess(
            @PathVariable @NotNull Long id,
            @RequestParam(required = false) String reason) {
        try {
            boolean result = processInstanceService.terminateProcess(id, reason);
            if (result) {
                return Result.success();
            } else {
                return Result.error("终止流程失败");
            }
        } catch (Exception e) {
            log.error("终止流程失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 挂起流程
     */
    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasAuthority('workflow:instance:suspend')")
    public Result<Void> suspendProcess(@PathVariable @NotNull Long id) {
        try {
            boolean result = processInstanceService.suspendProcess(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("挂起流程失败");
            }
        } catch (Exception e) {
            log.error("挂起流程失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 激活流程
     */
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('workflow:instance:activate')")
    public Result<Void> activateProcess(@PathVariable @NotNull Long id) {
        try {
            boolean result = processInstanceService.activateProcess(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("激活流程失败");
            }
        } catch (Exception e) {
            log.error("激活流程失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 统计各状态的流程实例数量
     */
    @GetMapping("/count-by-status")
    @PreAuthorize("hasAuthority('workflow:instance:list')")
    public Result<Map<String, Object>> countByStatus() {
        try {
            Long userId = getCurrentUserId();
            Map<String, Object> result = processInstanceService.countByStatus(userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("统计各状态的流程实例数量失败", e);
            return Result.error("统计失败");
        }
    }

    /**
     * 检查业务是否有进行中的流程
     */
    @GetMapping("/check-running")
    @PreAuthorize("hasAuthority('workflow:instance:query')")
    public Result<Boolean> checkRunningProcess(
            @RequestParam(required = false) String businessType,
            @RequestParam Long businessId) {
        try {
            boolean hasRunning;
            if (businessType != null && !businessType.isEmpty()) {
                WfProcessInstance instance = processInstanceService.getByBusiness(businessType, businessId);
                hasRunning = instance != null && "RUNNING".equals(instance.getInstanceStatus());
            } else {
                hasRunning = processInstanceService.hasRunningProcessByBusinessId(businessId);
            }
            return Result.success(hasRunning);
        } catch (Exception e) {
            log.error("检查业务是否有进行中的流程失败", e);
            return Result.error("检查失败");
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
