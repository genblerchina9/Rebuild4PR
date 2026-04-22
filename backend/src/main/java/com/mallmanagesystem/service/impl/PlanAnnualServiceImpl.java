package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.PlanAnnual;
import com.mallmanagesystem.entity.PlanDeptTarget;
import com.mallmanagesystem.entity.PlanIndicator;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.mapper.PlanAnnualMapper;
import com.mallmanagesystem.service.IDeptService;
import com.mallmanagesystem.service.IPlanAnnualService;
import com.mallmanagesystem.service.IPlanDeptTargetService;
import com.mallmanagesystem.service.IPlanIndicatorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class PlanAnnualServiceImpl extends ServiceImpl<PlanAnnualMapper, PlanAnnual> implements IPlanAnnualService {

    private final PlanAnnualMapper planAnnualMapper;
    private final IPlanIndicatorService planIndicatorService;
    private final IDeptService deptService;

    private IPlanDeptTargetService planDeptTargetService;

    public PlanAnnualServiceImpl(PlanAnnualMapper planAnnualMapper,
                                 IPlanIndicatorService planIndicatorService,
                                 IDeptService deptService) {
        this.planAnnualMapper = planAnnualMapper;
        this.planIndicatorService = planIndicatorService;
        this.deptService = deptService;
    }

    @Lazy
    @Autowired
    public void setPlanDeptTargetService(IPlanDeptTargetService planDeptTargetService) {
        this.planDeptTargetService = planDeptTargetService;
    }

    @Override
    public PageResult<PlanAnnual> getAnnualPage(Integer page, Integer size, String keyword, String planStatus) {
        LambdaQueryWrapper<PlanAnnual> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanAnnual::getDeleted, 0);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(PlanAnnual::getPlanName, keyword).or().like(PlanAnnual::getPreparedBy, keyword));
        }
        if (StringUtils.hasText(planStatus)) {
            wrapper.eq(PlanAnnual::getPlanStatus, planStatus);
        }
        wrapper.orderByDesc(PlanAnnual::getCreateTime);
        IPage<PlanAnnual> pageInfo = new Page<>(page, size);
        pageInfo = this.page(pageInfo, wrapper);
        return PageResult.of(pageInfo);
    }

    @Override
    public PlanAnnual getAnnualById(Long id) {
        PlanAnnual plan = this.getById(id);
        if (plan == null || plan.getDeleted() == 1) {
            throw BusinessException.notFound("年度计划不存在");
        }
        return plan;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createAnnual(PlanAnnual plan) {
        if (!StringUtils.hasText(plan.getPlanName())) {
            throw BusinessException.badRequest("计划名称不能为空");
        }
        if (plan.getOrgId() == null) {
            throw BusinessException.badRequest("请选择所属组织");
        }
        // 检查同一组织下年份唯一性
        LambdaQueryWrapper<PlanAnnual> check = new LambdaQueryWrapper<>();
        check.eq(PlanAnnual::getOrgId, plan.getOrgId())
             .eq(PlanAnnual::getPlanYear, plan.getPlanYear())
             .eq(PlanAnnual::getDeleted, 0);
        if (this.count(check) > 0) {
            throw BusinessException.badRequest("该组织该年度已存在计划");
        }
        if (plan.getPlanStatus() == null) plan.setPlanStatus("DRAFT");
        if (plan.getStatus() == null) plan.setStatus(1);
        if (plan.getSortOrder() == null) plan.setSortOrder(0);
        return this.save(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateAnnual(PlanAnnual plan) {
        getAnnualById(plan.getId());
        return this.updateById(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteAnnual(Long id) {
        PlanAnnual plan = getAnnualById(id);
        if (!"DRAFT".equals(plan.getPlanStatus())) {
            throw BusinessException.badRequest("仅草稿状态可删除");
        }
        // 物理删除：同时清理关联的 dept_target 和 task 数据
        planDeptTargetService.remove(new LambdaQueryWrapper<PlanDeptTarget>()
                .eq(PlanDeptTarget::getAnnualPlanId, id));
        return this.removeById(id);
    }

    @Override
    public PlanAnnual getActiveAnnual() {
        LambdaQueryWrapper<PlanAnnual> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanAnnual::getDeleted, 0).eq(PlanAnnual::getPlanStatus, "ACTIVE")
                .orderByDesc(PlanAnnual::getPlanYear).last("LIMIT 1");
        return this.getOne(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitForApproval(Long id) {
        PlanAnnual plan = getAnnualById(id);
        if (!"DRAFT".equals(plan.getPlanStatus())) {
            throw BusinessException.badRequest("仅草稿可提交审批");
        }
        plan.setPlanStatus("PENDING_APPROVAL");
        plan.setUpdateTime(LocalDateTime.now());
        return this.updateById(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean approveAnnual(Long id, String approvalStatus, String approvalComments, String approver) {
        PlanAnnual plan = getAnnualById(id);
        plan.setPlanStatus(approvalStatus);
        plan.setApprovedBy(approver);
        plan.setApprovalComments(approvalComments);
        plan.setApprovalDate(LocalDateTime.now());
        plan.setUpdateTime(LocalDateTime.now());
        return this.updateById(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean activateAnnual(Long id) {
        PlanAnnual plan = getAnnualById(id);
        if (!"APPROVED".equals(plan.getPlanStatus())) {
            throw BusinessException.badRequest("仅已审批计划可激活");
        }
        plan.setPlanStatus("ACTIVE");
        plan.setUpdateTime(LocalDateTime.now());
        return this.updateById(plan);
    }

    @Override
    public Map<String, Object> getAnnualStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", this.count(new LambdaQueryWrapper<PlanAnnual>().eq(PlanAnnual::getDeleted, 0)));
        stats.put("active", this.count(new LambdaQueryWrapper<PlanAnnual>().eq(PlanAnnual::getDeleted, 0).eq(PlanAnnual::getPlanStatus, "ACTIVE")));
        return stats;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncSummaryFromTargets(Long annualPlanId) {
        List<PlanDeptTarget> targets = planDeptTargetService.getTargetsByAnnualPlan(annualPlanId);
        if (targets.isEmpty()) return;

        // Load all related indicators
        List<Long> indicatorIds = new ArrayList<>();
        for (PlanDeptTarget t : targets) {
            indicatorIds.add(t.getIndicatorId());
        }
        List<PlanIndicator> indicators = planIndicatorService.listByIds(indicatorIds);
        Map<Long, PlanIndicator> indicatorMap = new HashMap<>();
        for (PlanIndicator ind : indicators) {
            indicatorMap.put(ind.getId(), ind);
        }

        // Group targets by summary_role
        Map<String, List<PlanDeptTarget>> byRole = new HashMap<>();
        for (PlanDeptTarget t : targets) {
            PlanIndicator ind = indicatorMap.get(t.getIndicatorId());
            if (ind != null && ind.getSummaryRole() != null && t.getAnnualTarget() != null) {
                if (!byRole.containsKey(ind.getSummaryRole())) {
                    byRole.put(ind.getSummaryRole(), new ArrayList<PlanDeptTarget>());
                }
                byRole.get(ind.getSummaryRole()).add(t);
            }
        }

        PlanAnnual plan = this.getById(annualPlanId);
        if (plan == null) return;

        // Sum-type roles
        if (byRole.containsKey("TOTAL_INCOME")) {
            BigDecimal sum = BigDecimal.ZERO;
            for (PlanDeptTarget t : byRole.get("TOTAL_INCOME")) {
                if (t.getAnnualTarget() != null) sum = sum.add(t.getAnnualTarget());
            }
            plan.setTotalIncomeTarget(sum);
        }
        if (byRole.containsKey("NOI")) {
            BigDecimal sum = BigDecimal.ZERO;
            for (PlanDeptTarget t : byRole.get("NOI")) {
                if (t.getAnnualTarget() != null) sum = sum.add(t.getAnnualTarget());
            }
            plan.setNoiTarget(sum);
        }
        if (byRole.containsKey("BUDGET")) {
            BigDecimal sum = BigDecimal.ZERO;
            for (PlanDeptTarget t : byRole.get("BUDGET")) {
                if (t.getAnnualTarget() != null) sum = sum.add(t.getAnnualTarget());
            }
            plan.setBudgetTotal(sum);
        }
        // Rate-type: weighted average or first value
        if (byRole.containsKey("LEASE_RATE")) {
            List<PlanDeptTarget> rateTargets = byRole.get("LEASE_RATE");
            if (!rateTargets.isEmpty()) {
                BigDecimal total = BigDecimal.ZERO;
                int count = 0;
                for (PlanDeptTarget t : rateTargets) {
                    if (t.getAnnualTarget() != null) {
                        total = total.add(t.getAnnualTarget());
                        count++;
                    }
                }
                if (count > 0) {
                    plan.setOverallLeaseRateTarget(total.divide(new BigDecimal(count), 2, RoundingMode.HALF_UP));
                }
            }
        }

        plan.setUpdateTime(LocalDateTime.now());
        this.updateById(plan);
    }

    @Override
    public Map<String, Object> getSummarySources(Long annualPlanId) {
        Map<String, Object> result = new HashMap<>();
        List<PlanDeptTarget> targets = planDeptTargetService.getTargetsByAnnualPlan(annualPlanId);
        if (targets.isEmpty()) {
            result.put("hasData", false);
            return result;
        }
        result.put("hasData", true);

        // Load indicators
        List<Long> indicatorIds = new ArrayList<>();
        for (PlanDeptTarget t : targets) {
            indicatorIds.add(t.getIndicatorId());
        }
        List<PlanIndicator> indicators = planIndicatorService.listByIds(indicatorIds);
        Map<Long, PlanIndicator> indicatorMap = new HashMap<>();
        for (PlanIndicator ind : indicators) {
            indicatorMap.put(ind.getId(), ind);
        }

        // Load departments
        List<Long> deptIds = new ArrayList<>();
        for (PlanDeptTarget t : targets) {
            if (t.getDeptId() != null) deptIds.add(t.getDeptId());
        }
        Map<Long, SysDept> deptMap = new HashMap<>();
        if (!deptIds.isEmpty()) {
            List<SysDept> depts = deptService.listByIds(deptIds);
            for (SysDept d : depts) {
                deptMap.put(d.getId(), d);
            }
        }

        // Group by summary_role
        Map<String, List<Map<String, Object>>> sources = new HashMap<>();
        for (PlanDeptTarget t : targets) {
            PlanIndicator ind = indicatorMap.get(t.getIndicatorId());
            if (ind == null || ind.getSummaryRole() == null) continue;
            Map<String, Object> item = new HashMap<>();
            item.put("deptTargetId", t.getId());
            item.put("deptId", t.getDeptId());
            String deptName = "";
            if (t.getDeptId() != null && deptMap.containsKey(t.getDeptId())) {
                deptName = deptMap.get(t.getDeptId()).getDeptName();
            }
            item.put("deptName", deptName);
            item.put("indicatorName", ind.getIndicatorName());
            item.put("targetValue", t.getAnnualTarget());
            String role = ind.getSummaryRole();
            if (!sources.containsKey(role)) {
                sources.put(role, new ArrayList<Map<String, Object>>());
            }
            sources.get(role).add(item);
        }
        result.put("sources", sources);
        return result;
    }
}
