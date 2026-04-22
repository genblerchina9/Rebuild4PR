package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.PlanDeptTarget;

import java.util.List;

public interface IPlanDeptTargetService extends IService<PlanDeptTarget> {

    List<PlanDeptTarget> getTargetsByAnnualPlan(Long annualPlanId);

    List<PlanDeptTarget> getTargetsByDepartment(Long annualPlanId, String department);

    boolean batchSaveTargets(List<PlanDeptTarget> targets);

    boolean updateTarget(PlanDeptTarget target);

    boolean decomposeToQuarterly(Long annualPlanId);

    PlanDeptTarget getTargetById(Long id);

    boolean initializeTargets(Long annualPlanId);
}
