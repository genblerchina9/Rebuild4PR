package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanAnnual;
import com.mallmanagesystem.service.IPlanAnnualService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/plan/annual")
@RequiredArgsConstructor
@Validated
public class PlanAnnualController {

    private final IPlanAnnualService planAnnualService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('plan:annual:list')")
    public Result<PageResult<PlanAnnual>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String planStatus) {
        return Result.success(planAnnualService.getAnnualPage(page, size, keyword, planStatus));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:annual:query')")
    public Result<PlanAnnual> getById(@PathVariable @NotNull Long id) {
        return Result.success(planAnnualService.getAnnualById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('plan:annual:create')")
    @Log(module = "计划管理", function = "创建年度计划", description = "创建年度计划",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody PlanAnnual plan) {
        return planAnnualService.createAnnual(plan) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('plan:annual:update')")
    @Log(module = "计划管理", function = "修改年度计划", description = "修改年度计划",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody PlanAnnual plan) {
        return planAnnualService.updateAnnual(plan) ? Result.success() : Result.error("修改失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:annual:delete')")
    @Log(module = "计划管理", function = "删除年度计划", description = "删除年度计划",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        return planAnnualService.deleteAnnual(id) ? Result.success() : Result.error("删除失败");
    }

    @PutMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('plan:annual:approve')")
    @Log(module = "计划管理", function = "提交审批", description = "提交年度计划审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable @NotNull Long id) {
        return planAnnualService.submitForApproval(id) ? Result.success() : Result.error("提交失败");
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('plan:annual:approve')")
    @Log(module = "计划管理", function = "审批年度计划", description = "审批年度计划",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable @NotNull Long id,
                                 @RequestParam String approvalStatus,
                                 @RequestParam(required = false) String approvalComments) {
        return planAnnualService.approveAnnual(id, approvalStatus, approvalComments, null) ? Result.success() : Result.error("审批失败");
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('plan:annual:approve')")
    @Log(module = "计划管理", function = "激活年度计划", description = "激活年度计划",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> activate(@PathVariable @NotNull Long id) {
        return planAnnualService.activateAnnual(id) ? Result.success() : Result.error("激活失败");
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('plan:annual:list')")
    public Result<PlanAnnual> getActive() {
        return Result.success(planAnnualService.getActiveAnnual());
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('plan:annual:list')")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(planAnnualService.getAnnualStatistics());
    }

    @GetMapping("/{id}/summary-sources")
    @PreAuthorize("hasAuthority('plan:annual:query')")
    public Result<Map<String, Object>> getSummarySources(@PathVariable @NotNull Long id) {
        return Result.success(planAnnualService.getSummarySources(id));
    }
}
