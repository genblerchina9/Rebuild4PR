package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.PlanQuarterly;
import com.mallmanagesystem.mapper.PlanQuarterlyMapper;
import com.mallmanagesystem.service.IPlanQuarterlyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanQuarterlyServiceImpl extends ServiceImpl<PlanQuarterlyMapper, PlanQuarterly> implements IPlanQuarterlyService {

    @Override
    public List<PlanQuarterly> getQuarterlyByAnnualPlan(Long annualPlanId) {
        LambdaQueryWrapper<PlanQuarterly> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanQuarterly::getAnnualPlanId, annualPlanId).eq(PlanQuarterly::getDeleted, 0)
                .orderByAsc(PlanQuarterly::getQuarter);
        return this.list(wrapper);
    }

    @Override
    public PlanQuarterly getQuarterlyById(Long id) {
        PlanQuarterly quarterly = this.getById(id);
        if (quarterly == null || quarterly.getDeleted() == 1) {
            throw BusinessException.notFound("季度计划不存在");
        }
        return quarterly;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createQuarterly(PlanQuarterly quarterly) {
        if (quarterly.getStatus() == null) quarterly.setStatus(1);
        return this.save(quarterly);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateQuarterly(PlanQuarterly quarterly) {
        getQuarterlyById(quarterly.getId());
        return this.updateById(quarterly);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean activateQuarterly(Long id) {
        PlanQuarterly quarterly = getQuarterlyById(id);
        quarterly.setQuarterStatus("ACTIVE");
        quarterly.setUpdateTime(LocalDateTime.now());
        return this.updateById(quarterly);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeQuarterly(Long id) {
        PlanQuarterly quarterly = getQuarterlyById(id);
        quarterly.setQuarterStatus("COMPLETED");
        quarterly.setUpdateTime(LocalDateTime.now());
        return this.updateById(quarterly);
    }
}
