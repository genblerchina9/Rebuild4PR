package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.MerchantPlan;
import com.mallmanagesystem.service.IMerchantPlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 招商计划管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Slf4j
@RestController
@RequestMapping("/merchant/plan")
@RequiredArgsConstructor
@Validated
public class MerchantPlanController {

    private final IMerchantPlanService merchantPlanService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<PageResult<MerchantPlan>> getPlanPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String planType,
            @RequestParam(required = false) String approvalStatus) {
        try {
            PageResult<MerchantPlan> result = merchantPlanService.getPlanPage(page, size, keyword, planType, approvalStatus);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询招商计划列表失败", e);
            return Result.error("查询招商计划列表失败");
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<List<MerchantPlan>> getAllPlans() {
        try {
            List<MerchantPlan> plans = merchantPlanService.getAllPlans();
            return Result.success(plans);
        } catch (Exception e) {
            log.error("获取所有招商计划列表失败", e);
            return Result.error("获取招商计划列表失败");
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:plan:query')")
    public Result<MerchantPlan> getPlanById(@PathVariable @NotNull Long id) {
        try {
            MerchantPlan plan = merchantPlanService.getPlanById(id);
            return Result.success(plan);
        } catch (Exception e) {
            log.error("根据ID获取招商计划详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('merchant:plan:create')")
    public Result<Void> createPlan(@Valid @RequestBody MerchantPlan plan) {
        try {
            boolean result = merchantPlanService.createPlan(plan);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建招商计划失败");
            }
        } catch (Exception e) {
            log.error("创建招商计划失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('merchant:plan:update')")
    public Result<Void> updatePlan(@Valid @RequestBody MerchantPlan plan) {
        try {
            boolean result = merchantPlanService.updatePlan(plan);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新招商计划失败");
            }
        } catch (Exception e) {
            log.error("更新招商计划失败", e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('merchant:plan:delete')")
    public Result<Void> deletePlan(@PathVariable @NotNull Long id) {
        try {
            boolean result = merchantPlanService.deletePlan(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除招商计划失败");
            }
        } catch (Exception e) {
            log.error("删除招商计划失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('merchant:plan:delete')")
    public Result<Void> deletePlans(@RequestBody List<Long> ids) {
        try {
            boolean result = merchantPlanService.deletePlans(ids);
            if (result) {
                return Result.success();
            } else {
                return Result.error("批量删除招商计划失败");
            }
        } catch (Exception e) {
            log.error("批量删除招商计划失败", e);
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAuthority('merchant:plan:update')")
    public Result<Void> updatePlanStatus(
            @PathVariable @NotNull Long id,
            @PathVariable @NotNull Integer status) {
        try {
            boolean result = merchantPlanService.updatePlanStatus(id, status);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新招商计划状态失败");
            }
        } catch (Exception e) {
            log.error("更新招商计划状态失败, id: {}, status: {}", id, status, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/check-name")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<Boolean> checkPlanNameExists(
            @RequestParam @NotBlank String planName,
            @RequestParam(required = false) Long excludeId) {
        try {
            boolean exists = merchantPlanService.checkPlanNameExists(planName, excludeId);
            return Result.success(!exists);
        } catch (Exception e) {
            log.error("检查计划名称是否存在失败, planName: {}, excludeId: {}", planName, excludeId, e);
            return Result.error("检查计划名称失败");
        }
    }

    @GetMapping("/approval-status/{approvalStatus}")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<List<MerchantPlan>> getPlansByApprovalStatus(@PathVariable @NotBlank String approvalStatus) {
        try {
            List<MerchantPlan> plans = merchantPlanService.getPlansByApprovalStatus(approvalStatus);
            return Result.success(plans);
        } catch (Exception e) {
            log.error("根据审批状态获取计划列表失败, approvalStatus: {}", approvalStatus, e);
            return Result.error("获取计划列表失败");
        }
    }

    @GetMapping("/responsible-person/{responsiblePerson}")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<List<MerchantPlan>> getPlansByResponsiblePerson(@PathVariable @NotBlank String responsiblePerson) {
        try {
            List<MerchantPlan> plans = merchantPlanService.getPlansByResponsiblePerson(responsiblePerson);
            return Result.success(plans);
        } catch (Exception e) {
            log.error("根据负责人获取计划列表失败, responsiblePerson: {}", responsiblePerson, e);
            return Result.error("获取计划列表失败");
        }
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<List<MerchantPlan>> getActivePlans() {
        try {
            List<MerchantPlan> plans = merchantPlanService.getActivePlans();
            return Result.success(plans);
        } catch (Exception e) {
            log.error("获取执行中的计划列表失败", e);
            return Result.error("获取执行中计划列表失败");
        }
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('merchant:plan:approve')")
    public Result<Void> approvePlan(
            @PathVariable @NotNull Long id,
            @RequestParam @NotBlank String approvalStatus,
            @RequestParam(required = false) String approvalComments,
            @RequestParam @NotBlank String approver) {
        try {
            boolean result = merchantPlanService.approvePlan(id, approvalStatus, approvalComments, approver);
            if (result) {
                return Result.success();
            } else {
                return Result.error("审批招商计划失败");
            }
        } catch (Exception e) {
            log.error("审批招商计划失败, id: {}, approvalStatus: {}", id, approvalStatus, e);
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('merchant:plan:list')")
    public Result<Map<String, Object>> getPlanStatistics() {
        try {
            Map<String, Object> statistics = merchantPlanService.getPlanStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取招商计划统计信息失败", e);
            return Result.error("获取统计信息失败");
        }
    }
}
