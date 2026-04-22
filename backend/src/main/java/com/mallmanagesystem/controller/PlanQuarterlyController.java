package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanQuarterly;
import com.mallmanagesystem.service.IPlanQuarterlyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/plan/quarterly")
@RequiredArgsConstructor
@Validated
public class PlanQuarterlyController {

    private final IPlanQuarterlyService planQuarterlyService;

    @GetMapping("/list/{annualPlanId}")
    @PreAuthorize("hasAuthority('plan:quarterly:list')")
    public Result<List<PlanQuarterly>> getList(@PathVariable @NotNull Long annualPlanId) {
        return Result.success(planQuarterlyService.getQuarterlyByAnnualPlan(annualPlanId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:quarterly:query')")
    public Result<PlanQuarterly> getById(@PathVariable @NotNull Long id) {
        return Result.success(planQuarterlyService.getQuarterlyById(id));
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('plan:quarterly:update')")
    @Log(module = "计划管理", function = "修改季度计划", description = "修改季度执行计划",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody PlanQuarterly quarterly) {
        return planQuarterlyService.updateQuarterly(quarterly) ? Result.success() : Result.error("修改失败");
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('plan:quarterly:update')")
    @Log(module = "计划管理", function = "激活季度计划", description = "激活季度计划",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> activate(@PathVariable @NotNull Long id) {
        return planQuarterlyService.activateQuarterly(id) ? Result.success() : Result.error("激活失败");
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('plan:quarterly:update')")
    @Log(module = "计划管理", function = "完成季度计划", description = "标记季度计划完成",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> complete(@PathVariable @NotNull Long id) {
        return planQuarterlyService.completeQuarterly(id) ? Result.success() : Result.error("操作失败");
    }
}
