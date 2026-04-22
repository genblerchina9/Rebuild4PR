package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanReview;

public interface IPlanReviewService extends IService<PlanReview> {

    PageResult<PlanReview> getReviewPage(Integer page, Integer size, Long annualPlanId, String reviewType);

    PlanReview getReviewById(Long id);

    boolean createReview(PlanReview review);

    boolean updateReview(PlanReview review);

    boolean publishReview(Long id);

    boolean deleteReview(Long id);
}
