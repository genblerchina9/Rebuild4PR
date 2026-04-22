package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.PlanQuarterly;

import java.util.List;

public interface IPlanQuarterlyService extends IService<PlanQuarterly> {

    List<PlanQuarterly> getQuarterlyByAnnualPlan(Long annualPlanId);

    PlanQuarterly getQuarterlyById(Long id);

    boolean createQuarterly(PlanQuarterly quarterly);

    boolean updateQuarterly(PlanQuarterly quarterly);

    boolean activateQuarterly(Long id);

    boolean completeQuarterly(Long id);
}
