package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanReview;
import com.mallmanagesystem.mapper.PlanReviewMapper;
import com.mallmanagesystem.service.IPlanReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanReviewServiceImpl extends ServiceImpl<PlanReviewMapper, PlanReview> implements IPlanReviewService {

    @Override
    public PageResult<PlanReview> getReviewPage(Integer page, Integer size, Long annualPlanId, String reviewType) {
        LambdaQueryWrapper<PlanReview> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanReview::getDeleted, 0);
        if (annualPlanId != null) {
            wrapper.eq(PlanReview::getAnnualPlanId, annualPlanId);
        }
        if (StringUtils.hasText(reviewType)) {
            wrapper.eq(PlanReview::getReviewType, reviewType);
        }
        wrapper.orderByDesc(PlanReview::getCreateTime);
        IPage<PlanReview> pageInfo = new Page<>(page, size);
        pageInfo = this.page(pageInfo, wrapper);
        return PageResult.of(pageInfo);
    }

    @Override
    public PlanReview getReviewById(Long id) {
        PlanReview review = this.getById(id);
        if (review == null || review.getDeleted() == 1) {
            throw BusinessException.notFound("复盘记录不存在");
        }
        return review;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createReview(PlanReview review) {
        if (review.getAnnualPlanId() == null) {
            throw BusinessException.badRequest("年度计划ID不能为空");
        }
        if (!StringUtils.hasText(review.getReviewType())) {
            throw BusinessException.badRequest("复盘类型不能为空");
        }
        if (review.getReviewStatus() == null) review.setReviewStatus("DRAFT");
        return this.save(review);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateReview(PlanReview review) {
        getReviewById(review.getId());
        return this.updateById(review);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean publishReview(Long id) {
        PlanReview review = getReviewById(id);
        review.setReviewStatus("PUBLISHED");
        review.setUpdateTime(LocalDateTime.now());
        return this.updateById(review);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteReview(Long id) {
        PlanReview review = getReviewById(id);
        if (!"DRAFT".equals(review.getReviewStatus())) {
            throw BusinessException.badRequest("仅草稿状态可删除");
        }
        review.setDeleted(1);
        return this.updateById(review);
    }
}
