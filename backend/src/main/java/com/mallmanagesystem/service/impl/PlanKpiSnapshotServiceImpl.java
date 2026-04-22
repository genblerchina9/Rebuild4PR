package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.PlanDeptTarget;
import com.mallmanagesystem.entity.PlanIndicator;
import com.mallmanagesystem.entity.PlanKpiSnapshot;
import com.mallmanagesystem.mapper.PlanKpiSnapshotMapper;
import com.mallmanagesystem.plan.calculator.KpiCalculator;
import com.mallmanagesystem.plan.calculator.KpiCalculatorRegistry;
import com.mallmanagesystem.service.IPlanDeptTargetService;
import com.mallmanagesystem.service.IPlanIndicatorService;
import com.mallmanagesystem.service.IPlanKpiSnapshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanKpiSnapshotServiceImpl extends ServiceImpl<PlanKpiSnapshotMapper, PlanKpiSnapshot> implements IPlanKpiSnapshotService {

    private final IPlanDeptTargetService planDeptTargetService;
    private final IPlanIndicatorService planIndicatorService;
    private final KpiCalculatorRegistry kpiCalculatorRegistry;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean captureSnapshot(Long annualPlanId) {
        List<PlanDeptTarget> targets = planDeptTargetService.getTargetsByAnnualPlan(annualPlanId);
        LocalDate today = LocalDate.now();
        String periodLabel = today.format(DateTimeFormatter.ofPattern("yyyy-MM"));

        for (PlanDeptTarget target : targets) {
            PlanIndicator indicator = planIndicatorService.getIndicatorById(target.getIndicatorId());
            if (indicator == null || !"AUTO".equals(indicator.getCalcMode())) {
                continue;
            }
            KpiCalculator calculator = kpiCalculatorRegistry.getCalculator(indicator.getIndicatorCode());
            if (calculator == null) {
                log.warn("未找到KPI计算器: {}", indicator.getIndicatorCode());
                continue;
            }
            try {
                // 计算年初至今的实际值
                String yearStart = target.getAnnualPlanId() != null ? today.getYear() + "-01-01" : today.toString();
                BigDecimal actualValue = calculator.calculate(yearStart, today.toString(), new HashMap<>());
                if (actualValue == null) continue;

                BigDecimal targetValue = target.getAnnualTarget();
                BigDecimal achievementRate = targetValue != null && targetValue.compareTo(BigDecimal.ZERO) > 0
                        ? actualValue.multiply(new BigDecimal("100")).divide(targetValue, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;

                // 创建快照
                PlanKpiSnapshot snapshot = new PlanKpiSnapshot();
                snapshot.setAnnualPlanId(annualPlanId);
                snapshot.setDeptTargetId(target.getId());
                snapshot.setSnapshotDate(today);
                snapshot.setSnapshotType("MONTHLY");
                snapshot.setPeriodLabel(periodLabel);
                snapshot.setTargetValue(targetValue);
                snapshot.setActualValue(actualValue);
                snapshot.setAchievementRate(achievementRate);
                snapshot.setCalcMethod("AUTO");
                snapshot.setSnapshotBy("system");
                snapshot.setDeleted(0);
                this.save(snapshot);
            } catch (Exception e) {
                log.error("KPI快照捕获失败: {}", indicator.getIndicatorCode(), e);
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean captureSingleSnapshot(Long deptTargetId) {
        PlanDeptTarget target = planDeptTargetService.getTargetById(deptTargetId);
        PlanIndicator indicator = planIndicatorService.getIndicatorById(target.getIndicatorId());
        if (indicator == null) return false;

        KpiCalculator calculator = kpiCalculatorRegistry.getCalculator(indicator.getIndicatorCode());
        if (calculator == null) return false;

        LocalDate today = LocalDate.now();
        BigDecimal actualValue = calculator.calculate(today.getYear() + "-01-01", today.toString(), new HashMap<>());
        if (actualValue == null) return false;

        BigDecimal targetValue = target.getAnnualTarget();
        BigDecimal achievementRate = targetValue != null && targetValue.compareTo(BigDecimal.ZERO) > 0
                ? actualValue.multiply(new BigDecimal("100")).divide(targetValue, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        PlanKpiSnapshot snapshot = new PlanKpiSnapshot();
        snapshot.setAnnualPlanId(target.getAnnualPlanId());
        snapshot.setDeptTargetId(deptTargetId);
        snapshot.setSnapshotDate(today);
        snapshot.setSnapshotType("MONTHLY");
        snapshot.setPeriodLabel(today.format(DateTimeFormatter.ofPattern("yyyy-MM")));
        snapshot.setTargetValue(targetValue);
        snapshot.setActualValue(actualValue);
        snapshot.setAchievementRate(achievementRate);
        snapshot.setCalcMethod(indicator.getCalcMode());
        snapshot.setSnapshotBy("manual");
        snapshot.setDeleted(0);
        return this.save(snapshot);
    }

    @Override
    public List<PlanKpiSnapshot> getKpiTrend(Long deptTargetId) {
        LambdaQueryWrapper<PlanKpiSnapshot> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PlanKpiSnapshot::getDeptTargetId, deptTargetId).eq(PlanKpiSnapshot::getDeleted, 0)
                .orderByAsc(PlanKpiSnapshot::getSnapshotDate);
        return this.list(wrapper);
    }

    @Override
    public Map<String, Object> getDashboardSummary(Long annualPlanId) {
        Map<String, Object> result = new HashMap<>();
        List<PlanDeptTarget> targets = planDeptTargetService.getTargetsByAnnualPlan(annualPlanId);

        Map<String, List<Map<String, Object>>> deptData = new HashMap<>();
        deptData.put("INVESTMENT", new ArrayList<>());
        deptData.put("OPERATION", new ArrayList<>());
        deptData.put("FINANCE", new ArrayList<>());

        for (PlanDeptTarget target : targets) {
            PlanIndicator indicator = planIndicatorService.getIndicatorById(target.getIndicatorId());
            // 获取最新快照
            LambdaQueryWrapper<PlanKpiSnapshot> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(PlanKpiSnapshot::getDeptTargetId, target.getId()).eq(PlanKpiSnapshot::getDeleted, 0)
                    .orderByDesc(PlanKpiSnapshot::getSnapshotDate).last("LIMIT 1");
            PlanKpiSnapshot latest = this.getOne(wrapper);

            Map<String, Object> item = new HashMap<>();
            item.put("targetId", target.getId());
            item.put("indicatorCode", indicator != null ? indicator.getIndicatorCode() : "");
            item.put("indicatorName", indicator != null ? indicator.getIndicatorName() : "");
            item.put("unit", indicator != null ? indicator.getUnit() : "");
            item.put("targetValue", target.getAnnualTarget());
            item.put("actualValue", latest != null ? latest.getActualValue() : BigDecimal.ZERO);
            item.put("achievementRate", latest != null ? latest.getAchievementRate() : BigDecimal.ZERO);

            String dept = target.getDepartment();
            if (deptData.containsKey(dept)) {
                deptData.get(dept).add(item);
            }
        }
        result.put("departments", deptData);
        return result;
    }

    @Override
    public List<Map<String, Object>> getComparison(Long annualPlanId, String department) {
        List<PlanDeptTarget> targets = planDeptTargetService.getTargetsByDepartment(annualPlanId, department);
        List<Map<String, Object>> result = new ArrayList<>();
        for (PlanDeptTarget target : targets) {
            PlanIndicator indicator = planIndicatorService.getIndicatorById(target.getIndicatorId());
            LambdaQueryWrapper<PlanKpiSnapshot> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(PlanKpiSnapshot::getDeptTargetId, target.getId()).eq(PlanKpiSnapshot::getDeleted, 0)
                    .orderByDesc(PlanKpiSnapshot::getSnapshotDate).last("LIMIT 1");
            PlanKpiSnapshot latest = this.getOne(wrapper);

            Map<String, Object> item = new HashMap<>();
            item.put("indicatorName", indicator != null ? indicator.getIndicatorName() : "");
            item.put("unit", indicator != null ? indicator.getUnit() : "");
            item.put("annualTarget", target.getAnnualTarget());
            item.put("q1Target", target.getQ1Target());
            item.put("q2Target", target.getQ2Target());
            item.put("q3Target", target.getQ3Target());
            item.put("q4Target", target.getQ4Target());
            item.put("actualValue", latest != null ? latest.getActualValue() : BigDecimal.ZERO);
            item.put("achievementRate", latest != null ? latest.getAchievementRate() : BigDecimal.ZERO);
            result.add(item);
        }
        return result;
    }
}
