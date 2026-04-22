package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.PlanIndicator;
import com.mallmanagesystem.mapper.PlanIndicatorMapper;
import com.mallmanagesystem.service.IPlanIndicatorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanIndicatorServiceImpl extends ServiceImpl<PlanIndicatorMapper, PlanIndicator> implements IPlanIndicatorService {

    @Override
    public List<PlanIndicator> getIndicatorList(String department) {
        LambdaQueryWrapper<PlanIndicator> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanIndicator::getDeleted, 0).eq(PlanIndicator::getStatus, 1);
        if (StringUtils.hasText(department)) {
            wrapper.eq(PlanIndicator::getDepartment, department);
        }
        wrapper.orderByAsc(PlanIndicator::getSortOrder);
        return this.list(wrapper);
    }

    @Override
    public PlanIndicator getIndicatorById(Long id) {
        PlanIndicator indicator = this.getById(id);
        if (indicator == null || indicator.getDeleted() == 1) {
            throw BusinessException.notFound("指标不存在");
        }
        return indicator;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createIndicator(PlanIndicator indicator) {
        if (!StringUtils.hasText(indicator.getIndicatorCode())) {
            throw BusinessException.badRequest("指标编码不能为空");
        }
        if (!StringUtils.hasText(indicator.getIndicatorName())) {
            throw BusinessException.badRequest("指标名称不能为空");
        }
        if (indicator.getStatus() == null) indicator.setStatus(1);
        if (indicator.getSortOrder() == null) indicator.setSortOrder(0);
        return this.save(indicator);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateIndicator(PlanIndicator indicator) {
        getIndicatorById(indicator.getId());
        return this.updateById(indicator);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteIndicator(Long id) {
        PlanIndicator indicator = getIndicatorById(id);
        indicator.setDeleted(1);
        return this.updateById(indicator);
    }

    @Override
    public PlanIndicator getByCode(String code) {
        LambdaQueryWrapper<PlanIndicator> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanIndicator::getIndicatorCode, code).eq(PlanIndicator::getDeleted, 0).last("LIMIT 1");
        return this.getOne(wrapper);
    }

    @Override
    public List<PlanIndicator> getIndicatorsByDepartment(String department) {
        LambdaQueryWrapper<PlanIndicator> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanIndicator::getDeleted, 0).eq(PlanIndicator::getStatus, 1);
        if (StringUtils.hasText(department)) {
            wrapper.eq(PlanIndicator::getDepartment, department);
        }
        wrapper.orderByAsc(PlanIndicator::getSortOrder);
        return this.list(wrapper);
    }
}
