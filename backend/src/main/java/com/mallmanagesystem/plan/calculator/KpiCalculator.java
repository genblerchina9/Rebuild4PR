package com.mallmanagesystem.plan.calculator;

import java.math.BigDecimal;
import java.util.Map;

/**
 * KPI计算器接口
 * 每个指标类型实现此接口，由KpiCalculatorRegistry自动注册
 */
public interface KpiCalculator {

    /**
     * 返回对应的指标编码
     */
    String getIndicatorCode();

    /**
     * 计算指定期间的KPI实际值
     *
     * @param periodStart 期间开始日期 yyyy-MM-dd
     * @param periodEnd   期间结束日期 yyyy-MM-dd
     * @param params      额外参数（如buildingId等）
     * @return 计算结果，无法计算时返回null
     */
    BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params);
}
