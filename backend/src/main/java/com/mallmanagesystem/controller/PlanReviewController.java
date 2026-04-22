package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanReview;
import com.mallmanagesystem.service.IPlanReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;

@Slf4j
@RestController
@RequestMapping("/plan/review")
@RequiredArgsConstructor
@Validated
public class PlanReviewController {

    private final IPlanReviewService planReviewService;

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('plan:review:list')")
    public Result<PageResult<PlanReview>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long annualPlanId,
            @RequestParam(required = false) String reviewType) {
        return Result.success(planReviewService.getReviewPage(page, size, annualPlanId, reviewType));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:review:query')")
    public Result<PlanReview> getById(@PathVariable @NotNull Long id) {
        return Result.success(planReviewService.getReviewById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('plan:review:create')")
    @Log(module = "计划管理", function = "创建复盘", description = "创建计划复盘记录",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody PlanReview review) {
        return planReviewService.createReview(review) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('plan:review:update')")
    @Log(module = "计划管理", function = "修改复盘", description = "修改复盘记录",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody PlanReview review) {
        return planReviewService.updateReview(review) ? Result.success() : Result.error("修改失败");
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('plan:review:update')")
    @Log(module = "计划管理", function = "发布复盘", description = "发布复盘记录",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> publish(@PathVariable @NotNull Long id) {
        return planReviewService.publishReview(id) ? Result.success() : Result.error("发布失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:review:delete')")
    @Log(module = "计划管理", function = "删除复盘", description = "删除复盘记录",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        return planReviewService.deleteReview(id) ? Result.success() : Result.error("删除失败");
    }
}
