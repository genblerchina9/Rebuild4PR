package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.PlanAnnual;
import com.mallmanagesystem.entity.PlanDeptTarget;
import com.mallmanagesystem.entity.PlanIndicator;
import com.mallmanagesystem.entity.PlanQuarterly;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.mapper.PlanDeptTargetMapper;
import com.mallmanagesystem.service.IDeptService;
import com.mallmanagesystem.service.IPlanAnnualService;
import com.mallmanagesystem.service.IPlanDeptTargetService;
import com.mallmanagesystem.service.IPlanIndicatorService;
import com.mallmanagesystem.service.IPlanQuarterlyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class PlanDeptTargetServiceImpl extends ServiceImpl<PlanDeptTargetMapper, PlanDeptTarget> implements IPlanDeptTargetService {

    private final IPlanQuarterlyService planQuarterlyService;
    private final IPlanIndicatorService planIndicatorService;
    private final IDeptService deptService;

    private IPlanAnnualService planAnnualService;

    public PlanDeptTargetServiceImpl(IPlanQuarterlyService planQuarterlyService,
                                     IPlanIndicatorService planIndicatorService,
                                     IDeptService deptService) {
        this.planQuarterlyService = planQuarterlyService;
        this.planIndicatorService = planIndicatorService;
        this.deptService = deptService;
    }

    @Lazy
    @Autowired
    public void setPlanAnnualService(IPlanAnnualService planAnnualService) {
        this.planAnnualService = planAnnualService;
    }

    @Override
    public List<PlanDeptTarget> getTargetsByAnnualPlan(Long annualPlanId) {
        LambdaQueryWrapper<PlanDeptTarget> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanDeptTarget::getAnnualPlanId, annualPlanId).eq(PlanDeptTarget::getDeleted, 0)
                .orderByAsc(PlanDeptTarget::getDepartment).orderByAsc(PlanDeptTarget::getSortOrder);
        return this.list(wrapper);
    }

    @Override
    public List<PlanDeptTarget> getTargetsByDepartment(Long annualPlanId, String department) {
        LambdaQueryWrapper<PlanDeptTarget> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanDeptTarget::getAnnualPlanId, annualPlanId).eq(PlanDeptTarget::getDeleted, 0);
        if (StringUtils.hasText(department)) {
            wrapper.eq(PlanDeptTarget::getDepartment, department);
        }
        wrapper.orderByAsc(PlanDeptTarget::getSortOrder);
        return this.list(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean batchSaveTargets(List<PlanDeptTarget> targets) {
        if (targets == null || targets.isEmpty()) {
            throw BusinessException.badRequest("目标列表不能为空");
        }
        for (PlanDeptTarget target : targets) {
            if (target.getId() != null) {
                this.updateById(target);
            } else {
                if (target.getStatus() == null) target.setStatus(1);
                if (target.getTargetStatus() == null) target.setTargetStatus("ACTIVE");
                this.save(target);
            }
        }
        planAnnualService.syncSummaryFromTargets(targets.get(0).getAnnualPlanId());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTarget(PlanDeptTarget target) {
        getTargetById(target.getId());
        boolean result = this.updateById(target);
        planAnnualService.syncSummaryFromTargets(target.getAnnualPlanId());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean decomposeToQuarterly(Long annualPlanId) {
        PlanAnnual annual = planAnnualService.getAnnualById(annualPlanId);
        int year = annual.getPlanYear();
        for (int q = 1; q <= 4; q++) {
            PlanQuarterly quarterly = new PlanQuarterly();
            quarterly.setAnnualPlanId(annualPlanId);
            quarterly.setQuarter(q);
            quarterly.setPlanName(year + "年Q" + q + "季度执行计划");
            quarterly.setYearQuarter(year + "-Q" + q);
            quarterly.setStartDate(LocalDate.of(year, (q - 1) * 3 + 1, 1));
            quarterly.setEndDate(LocalDate.of(year, q * 3, q == 4 ? 31 : (q * 3 == 6 ? 30 : (q * 3 == 9 ? 30 : 31))));
            quarterly.setQuarterStatus("DRAFT");
            quarterly.setStatus(1);
            planQuarterlyService.createQuarterly(quarterly);
        }
        return true;
    }

    @Override
    public PlanDeptTarget getTargetById(Long id) {
        PlanDeptTarget target = this.getById(id);
        if (target == null || target.getDeleted() == 1) {
            throw BusinessException.notFound("部门目标不存在");
        }
        return target;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean initializeTargets(Long annualPlanId) {
        // 1. Get all enabled indicators
        List<PlanIndicator> indicators = planIndicatorService.getIndicatorList(null);
        if (indicators.isEmpty()) {
            throw BusinessException.badRequest("未找到启用的KPI指标，请先在指标管理中创建指标");
        }

        // 2. Get annual plan first (need orgId for dept filtering)
        PlanAnnual annualPlan = planAnnualService.getAnnualById(annualPlanId);

        // 3. Get leaf departments filtered by org_id
        LambdaQueryWrapper<SysDept> deptWrapper = new LambdaQueryWrapper<>();
        deptWrapper.eq(SysDept::getStatus, 1)
                   .eq(SysDept::getDeleted, 0)
                   .eq(SysDept::getIsLeaf, 1);
        if (annualPlan.getOrgId() != null) {
            deptWrapper.eq(SysDept::getOrgId, annualPlan.getOrgId());
        }
        List<SysDept> leafDepts = deptService.list(deptWrapper);
        if (leafDepts.isEmpty()) {
            throw BusinessException.badRequest("未找到该组织下的末级部门，请先在部门管理中创建部门");
        }

        // 3. Group departments by dept_category
        Map<String, List<SysDept>> deptsByCategory = new HashMap<>();
        for (SysDept dept : leafDepts) {
            String category = dept.getDeptCategory();
            if (category != null) {
                if (!deptsByCategory.containsKey(category)) {
                    deptsByCategory.put(category, new ArrayList<SysDept>());
                }
                deptsByCategory.get(category).add(dept);
            }
        }

        // 4. Get existing targets for this plan (for idempotency)
        List<PlanDeptTarget> existingTargets = getTargetsByAnnualPlan(annualPlanId);
        Set<String> existingKeys = new HashSet<>();
        for (PlanDeptTarget t : existingTargets) {
            existingKeys.add(t.getDeptId() + "_" + t.getIndicatorId());
        }

        // 5. Create dept_target for each (indicator x matched department)
        List<PlanDeptTarget> newTargets = new ArrayList<>();
        for (PlanIndicator indicator : indicators) {
            String category = indicator.getDepartment();
            List<SysDept> matchedDepts = deptsByCategory.get(category);
            if (matchedDepts == null || matchedDepts.isEmpty()) continue;

            for (SysDept dept : matchedDepts) {
                String key = dept.getId() + "_" + indicator.getId();
                if (existingKeys.contains(key)) continue;

                PlanDeptTarget target = new PlanDeptTarget();
                target.setAnnualPlanId(annualPlanId);
                target.setDepartment(category);
                target.setDeptId(dept.getId());
                target.setIndicatorId(indicator.getId());
                target.setAnnualTarget(null);
                target.setResponsiblePerson(dept.getLeader());
                target.setWeight(BigDecimal.ZERO);
                target.setTargetStatus("ACTIVE");
                target.setStatus(1);
                target.setSortOrder(indicator.getSortOrder());
                newTargets.add(target);
            }
        }

        if (!newTargets.isEmpty()) {
            this.saveBatch(newTargets);
        }
        return true;
    }
}
