package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.PlanKpiSnapshot;

import java.util.List;
import java.util.Map;

public interface IPlanKpiSnapshotService extends IService<PlanKpiSnapshot> {

    boolean captureSnapshot(Long annualPlanId);

    boolean captureSingleSnapshot(Long deptTargetId);

    List<PlanKpiSnapshot> getKpiTrend(Long deptTargetId);

    Map<String, Object> getDashboardSummary(Long annualPlanId);

    List<Map<String, Object>> getComparison(Long annualPlanId, String department);
}
