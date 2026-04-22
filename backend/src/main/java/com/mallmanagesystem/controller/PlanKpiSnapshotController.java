package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanKpiSnapshot;
import com.mallmanagesystem.service.IPlanKpiSnapshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/plan/kpi")
@RequiredArgsConstructor
@Validated
public class PlanKpiSnapshotController {

    private final IPlanKpiSnapshotService planKpiSnapshotService;

    @PostMapping("/capture")
    @PreAuthorize("hasAuthority('plan:kpi:capture')")
    @Log(module = "计划管理", function = "刷新KPI", description = "手动刷新全部KPI快照",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> capture(@RequestParam @NotNull Long annualPlanId) {
        return planKpiSnapshotService.captureSnapshot(annualPlanId) ? Result.success() : Result.error("刷新失败");
    }

    @PostMapping("/capture/{deptTargetId}")
    @PreAuthorize("hasAuthority('plan:kpi:capture')")
    @Log(module = "计划管理", function = "刷新单项KPI", description = "手动刷新单项KPI快照",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> captureSingle(@PathVariable @NotNull Long deptTargetId) {
        return planKpiSnapshotService.captureSingleSnapshot(deptTargetId) ? Result.success() : Result.error("刷新失败");
    }

    @GetMapping("/trend/{deptTargetId}")
    @PreAuthorize("hasAuthority('plan:kpi:list')")
    public Result<List<PlanKpiSnapshot>> getTrend(@PathVariable @NotNull Long deptTargetId) {
        return Result.success(planKpiSnapshotService.getKpiTrend(deptTargetId));
    }

    @GetMapping("/dashboard/{annualPlanId}")
    @PreAuthorize("hasAuthority('plan:kpi:list')")
    public Result<Map<String, Object>> getDashboard(@PathVariable @NotNull Long annualPlanId) {
        return Result.success(planKpiSnapshotService.getDashboardSummary(annualPlanId));
    }

    @GetMapping("/comparison")
    @PreAuthorize("hasAuthority('plan:kpi:list')")
    public Result<List<Map<String, Object>>> getComparison(
            @RequestParam @NotNull Long annualPlanId,
            @RequestParam(required = false) String department) {
        return Result.success(planKpiSnapshotService.getComparison(annualPlanId, department));
    }
}
