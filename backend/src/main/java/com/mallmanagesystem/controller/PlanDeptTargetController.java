package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanDeptTarget;
import com.mallmanagesystem.service.IPlanDeptTargetService;
import com.mallmanagesystem.service.IPlanKpiSnapshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/plan/dept-target")
@RequiredArgsConstructor
@Validated
public class PlanDeptTargetController {

    private final IPlanDeptTargetService planDeptTargetService;
    private final IPlanKpiSnapshotService planKpiSnapshotService;

    @GetMapping("/list/{annualPlanId}")
    @PreAuthorize("hasAuthority('plan:target:list')")
    public Result<List<PlanDeptTarget>> getList(@PathVariable @NotNull Long annualPlanId) {
        return Result.success(planDeptTargetService.getTargetsByAnnualPlan(annualPlanId));
    }

    @GetMapping("/list/{annualPlanId}/{department}")
    @PreAuthorize("hasAuthority('plan:target:list')")
    public Result<List<PlanDeptTarget>> getListByDept(@PathVariable @NotNull Long annualPlanId,
                                                       @PathVariable String department) {
        return Result.success(planDeptTargetService.getTargetsByDepartment(annualPlanId, department));
    }

    @PostMapping("/batch-save")
    @PreAuthorize("hasAuthority('plan:target:create')")
    @Log(module = "计划管理", function = "批量保存目标", description = "批量保存部门KPI目标",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> batchSave(@RequestBody List<PlanDeptTarget> targets) {
        return planDeptTargetService.batchSaveTargets(targets) ? Result.success() : Result.error("保存失败");
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('plan:target:update')")
    @Log(module = "计划管理", function = "修改目标", description = "修改部门KPI目标",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody PlanDeptTarget target) {
        return planDeptTargetService.updateTarget(target) ? Result.success() : Result.error("修改失败");
    }

    @PostMapping("/decompose")
    @PreAuthorize("hasAuthority('plan:target:create')")
    @Log(module = "计划管理", function = "拆分季度计划", description = "将年度目标拆分为季度计划",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> decompose(@RequestParam @NotNull Long annualPlanId) {
        return planDeptTargetService.decomposeToQuarterly(annualPlanId) ? Result.success() : Result.error("拆分失败");
    }

    @PostMapping("/initialize/{annualPlanId}")
    @PreAuthorize("hasAuthority('plan:target:create')")
    @Log(module = "计划管理", function = "初始化部门目标", description = "根据指标定义和组织架构初始化部门KPI目标",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> initialize(@PathVariable @NotNull Long annualPlanId) {
        return planDeptTargetService.initializeTargets(annualPlanId) ? Result.success() : Result.error("初始化失败");
    }

    @GetMapping("/{id}/kpi-trend")
    @PreAuthorize("hasAuthority('plan:target:list')")
    public Result<?> getKpiTrend(@PathVariable @NotNull Long id) {
        return Result.success(planKpiSnapshotService.getKpiTrend(id));
    }
}
