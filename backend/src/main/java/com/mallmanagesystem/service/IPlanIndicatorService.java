package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.PlanIndicator;

import java.util.List;

public interface IPlanIndicatorService extends IService<PlanIndicator> {

    List<PlanIndicator> getIndicatorList(String department);

    PlanIndicator getIndicatorById(Long id);

    boolean createIndicator(PlanIndicator indicator);

    boolean updateIndicator(PlanIndicator indicator);

    boolean deleteIndicator(Long id);

    PlanIndicator getByCode(String code);

    List<PlanIndicator> getIndicatorsByDepartment(String department);
}
