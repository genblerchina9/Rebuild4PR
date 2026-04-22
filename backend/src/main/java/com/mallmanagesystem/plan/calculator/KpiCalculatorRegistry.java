package com.mallmanagesystem.plan.calculator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * KPI计算器注册中心
 * 自动发现所有KpiCalculator实现并注册
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KpiCalculatorRegistry {

    private final List<KpiCalculator> calculators;
    private final Map<String, KpiCalculator> calculatorMap = new HashMap<>();

    @PostConstruct
    public void init() {
        for (KpiCalculator calculator : calculators) {
            String code = calculator.getIndicatorCode();
            calculatorMap.put(code, calculator);
            log.info("注册KPI计算器: {}", code);
        }
        log.info("KPI计算器注册完成，共{}个", calculatorMap.size());
    }

    /**
     * 根据指标编码获取计算器
     */
    public KpiCalculator getCalculator(String indicatorCode) {
        return calculatorMap.get(indicatorCode);
    }

    /**
     * 检查指标编码是否有对应的计算器
     */
    public boolean hasCalculator(String indicatorCode) {
        return calculatorMap.containsKey(indicatorCode);
    }

    /**
     * 获取所有已注册的指标编码
     */
    public java.util.Set<String> getRegisteredCodes() {
        return calculatorMap.keySet();
    }
}
