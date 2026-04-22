package com.mallmanagesystem.plan.calculator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 商户满意度计算器（手动录入）
 * 数据来源为问卷调查，自动计算器返回null，由SnapshotService在手动录入时保存
 */
@Component
@RequiredArgsConstructor
public class OperationsSatisfactionCalculator implements KpiCalculator {

    @Override
    public String getIndicatorCode() {
        return "OPERATIONS_SATISFACTION";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        // MANUAL模式：从params中获取手动录入的值，若无则返回null
        if (params != null && params.containsKey("manualValue")) {
            Object val = params.get("manualValue");
            if (val instanceof BigDecimal) return (BigDecimal) val;
            if (val instanceof Number) return new BigDecimal(val.toString());
        }
        return null;
    }
}
