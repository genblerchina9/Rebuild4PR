package com.mallmanagesystem.kpi;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * KPI计算器工厂 — 根据角色Key获取对应的计算策略
 */
@Component
public class KpiCalculatorFactory {

    private final Map<String, KpiCalculator> calculatorMap = new HashMap<>();

    public KpiCalculatorFactory(List<KpiCalculator> calculators) {
        for (KpiCalculator calc : calculators) {
            calculatorMap.put(calc.getRoleKey(), calc);
        }
    }

    public KpiCalculator getCalculator(String roleKey) {
        return calculatorMap.get(roleKey);
    }

    public boolean hasCalculator(String roleKey) {
        return calculatorMap.containsKey(roleKey);
    }
}
