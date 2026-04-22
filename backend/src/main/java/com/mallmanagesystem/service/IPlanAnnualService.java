package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanAnnual;

import java.util.Map;

public interface IPlanAnnualService extends IService<PlanAnnual> {

    PageResult<PlanAnnual> getAnnualPage(Integer page, Integer size, String keyword, String planStatus);

    PlanAnnual getAnnualById(Long id);

    boolean createAnnual(PlanAnnual plan);

    boolean updateAnnual(PlanAnnual plan);

    boolean deleteAnnual(Long id);

    PlanAnnual getActiveAnnual();

    boolean submitForApproval(Long id);

    boolean approveAnnual(Long id, String approvalStatus, String approvalComments, String approver);

    boolean activateAnnual(Long id);

    Map<String, Object> getAnnualStatistics();

    void syncSummaryFromTargets(Long annualPlanId);

    Map<String, Object> getSummarySources(Long annualPlanId);
}
