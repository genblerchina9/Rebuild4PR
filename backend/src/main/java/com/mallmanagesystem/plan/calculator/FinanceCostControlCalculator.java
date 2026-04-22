package com.mallmanagesystem.plan.calculator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 费用控制率计算器（混合模式）
 * 收入部分自动计算，费用部分手动录入
 * 返回 params 中的手动值，若无则返回null
 * 控制率 = 预算费用 / 实际费用 * 100，由SnapshotService根据录入数据计算
 */
@Component
@RequiredArgsConstructor
public class FinanceCostControlCalculator implements KpiCalculator {

    @Override
    public String getIndicatorCode() {
        return "FINANCE_COST_CONTROL";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        // HYBRID模式：从params中获取手动录入的实际费用
        if (params != null && params.containsKey("manualValue")) {
            Object val = params.get("manualValue");
            if (val instanceof BigDecimal) return (BigDecimal) val;
            if (val instanceof Number) return new BigDecimal(val.toString());
        }
        return null;
    }
}
