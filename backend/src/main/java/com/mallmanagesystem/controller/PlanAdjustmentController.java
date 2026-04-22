package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanAdjustment;
import com.mallmanagesystem.service.IPlanAdjustmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;

@Slf4j
@RestController
@RequestMapping("/plan/adjustment")
@RequiredArgsConstructor
@Validated
public class PlanAdjustmentController {

    private final IPlanAdjustmentService planAdjustmentService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('plan:adjustment:list')")
    public Result<PageResult<PlanAdjustment>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long annualPlanId,
            @RequestParam(required = false) String adjustmentStatus) {
        return Result.success(planAdjustmentService.getAdjustmentPage(page, size, annualPlanId, adjustmentStatus));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:adjustment:query')")
    public Result<PlanAdjustment> getById(@PathVariable @NotNull Long id) {
        return Result.success(planAdjustmentService.getAdjustmentById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('plan:adjustment:create')")
    @Log(module = "计划管理", function = "申请调整", description = "申请目标调整",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody PlanAdjustment adjustment) {
        return planAdjustmentService.createAdjustment(adjustment) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('plan:adjustment:approve')")
    @Log(module = "计划管理", function = "提交调整审批", description = "提交目标调整审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable @NotNull Long id) {
        return planAdjustmentService.submitForApproval(id) ? Result.success() : Result.error("提交失败");
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('plan:adjustment:approve')")
    @Log(module = "计划管理", function = "审批调整", description = "审批目标调整",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable @NotNull Long id,
                                 @RequestParam boolean approved,
                                 @RequestParam(required = false) String approvalComments) {
        return planAdjustmentService.approveAdjustment(id, approved, approvalComments) ? Result.success() : Result.error("审批失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:adjustment:delete')")
    @Log(module = "计划管理", function = "删除调整", description = "删除调整记录",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        return planAdjustmentService.deleteAdjustment(id) ? Result.success() : Result.error("删除失败");
    }
}
