package com.mallmanagesystem.kpi;

import com.mallmanagesystem.vo.report.KpiIndicatorVO;

import java.util.List;

/**
 * KPI指标计算策略接口
 */
public interface KpiCalculator {

    /**
     * 该计算器对应的角色Key
     */
    String getRoleKey();

    /**
     * 计算指定周期的KPI指标列表
     *
     * @param userId     用户ID
     * @param username   用户名
     * @param periodType 周期类型: MONTH / QUARTER
     * @param year       年份
     * @param month      月份（季度取起始月）
     * @return KPI指标列表（不含目标值和达成率，由Service层填充）
     */
    List<KpiIndicatorVO> calculate(Long userId, String username, String periodType, Integer year, Integer month);
}
