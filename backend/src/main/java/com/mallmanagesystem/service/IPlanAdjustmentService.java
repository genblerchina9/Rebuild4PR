package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanAdjustment;

public interface IPlanAdjustmentService extends IService<PlanAdjustment> {

    PageResult<PlanAdjustment> getAdjustmentPage(Integer page, Integer size, Long annualPlanId, String adjustmentStatus);

    PlanAdjustment getAdjustmentById(Long id);

    boolean createAdjustment(PlanAdjustment adjustment);

    boolean submitForApproval(Long id);

    boolean approveAdjustment(Long id, boolean approved, String approvalComments);

    boolean deleteAdjustment(Long id);
}
