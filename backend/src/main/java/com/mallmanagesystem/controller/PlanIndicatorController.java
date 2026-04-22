package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanIndicator;
import com.mallmanagesystem.enums.DeptCategoryEnum;
import com.mallmanagesystem.service.IPlanIndicatorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/plan/indicator")
@RequiredArgsConstructor
@Validated
public class PlanIndicatorController {

    private final IPlanIndicatorService planIndicatorService;

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('plan:indicator:list')")
    public Result<List<PlanIndicator>> getList(@RequestParam(required = false) String department) {
        return Result.success(planIndicatorService.getIndicatorList(department));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:indicator:query')")
    public Result<PlanIndicator> getById(@PathVariable @NotNull Long id) {
        return Result.success(planIndicatorService.getIndicatorById(id));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('plan:indicator:create')")
    @Log(module = "计划管理", function = "创建指标", description = "创建KPI指标",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody PlanIndicator indicator) {
        return planIndicatorService.createIndicator(indicator) ? Result.success() : Result.error("创建失败");
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('plan:indicator:update')")
    @Log(module = "计划管理", function = "修改指标", description = "修改KPI指标",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody PlanIndicator indicator) {
        return planIndicatorService.updateIndicator(indicator) ? Result.success() : Result.error("修改失败");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('plan:indicator:delete')")
    @Log(module = "计划管理", function = "删除指标", description = "删除KPI指标",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        return planIndicatorService.deleteIndicator(id) ? Result.success() : Result.error("删除失败");
    }

    @GetMapping("/dept-categories")
    @PreAuthorize("hasAuthority('plan:indicator:list')")
    public Result<List<Map<String, String>>> getDeptCategories() {
        DeptCategoryEnum[] categories = DeptCategoryEnum.values();
        List<Map<String, String>> result = new ArrayList<>();
        for (DeptCategoryEnum cat : categories) {
            if ("INVESTMENT".equals(cat.getCode()) || "OPERATION".equals(cat.getCode()) ||
                "FINANCE".equals(cat.getCode()) || "SALES".equals(cat.getCode()) ||
                "PURCHASE".equals(cat.getCode())) {
                Map<String, String> item = new HashMap<>();
                item.put("code", cat.getCode());
                item.put("description", cat.getDescription());
                result.add(item);
            }
        }
        return Result.success(result);
    }
}
