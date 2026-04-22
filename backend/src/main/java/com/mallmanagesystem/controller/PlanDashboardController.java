package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.PlanAnnual;
import com.mallmanagesystem.service.IPlanAnnualService;
import com.mallmanagesystem.service.IPlanKpiSnapshotService;
import com.mallmanagesystem.service.IPlanTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/plan/dashboard")
@RequiredArgsConstructor
public class PlanDashboardController {

    private final IPlanKpiSnapshotService planKpiSnapshotService;
    private final IPlanTaskService planTaskService;
    private final IPlanAnnualService planAnnualService;

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('plan:dashboard:view')")
    public Result<Map<String, Object>> getOverview() {
        Map<String, Object> result = new HashMap<>();

        // 1. Task statistics
        result.put("taskStatistics", planTaskService.getTaskStatistics(null));

        // 2. Active plan overview + department KPI
        PlanAnnual activePlan = planAnnualService.getActiveAnnual();
        if (activePlan != null) {
            Map<String, Object> planOverview = new HashMap<>();
            planOverview.put("planName", activePlan.getPlanName());
            planOverview.put("planYear", activePlan.getPlanYear());
            planOverview.put("planStatus", activePlan.getPlanStatus());
            planOverview.put("totalIncomeTarget", activePlan.getTotalIncomeTarget());
            planOverview.put("noiTarget", activePlan.getNoiTarget());
            planOverview.put("overallLeaseRateTarget", activePlan.getOverallLeaseRateTarget());
            planOverview.put("budgetTotal", activePlan.getBudgetTotal());
            result.put("planOverview", planOverview);

            // Department KPI dashboard
            result.put("departments", planKpiSnapshotService.getDashboardSummary(activePlan.getId()).get("departments"));
        }

        return Result.success(result);
    }

    @GetMapping("/department/{department}")
    @PreAuthorize("hasAuthority('plan:dashboard:view')")
    public Result<Map<String, Object>> getByDepartment(@PathVariable String department) {
        Map<String, Object> result = new HashMap<>();
        result.put("department", department);
        return Result.success(result);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAuthority('plan:dashboard:view')")
    public Result<List<Map<String, Object>>> getAlerts() {
        List<Map<String, Object>> alerts = new ArrayList<>();
        return Result.success(alerts);
    }
}
