package com.mallmanagesystem.plan.calculator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * NOI（净营业收入）计算器（混合模式）
 * 收入部分自动计算，运营成本手动录入
 * 返回 params 中的手动值，若无则返回null
 * NOI = 总收入 - 运营成本，由SnapshotService根据录入数据计算
 */
@Component
@RequiredArgsConstructor
public class FinanceNoiCalculator implements KpiCalculator {

    @Override
    public String getIndicatorCode() {
        return "FINANCE_NOI";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        // HYBRID模式：从params中获取手动录入的运营成本
        if (params != null && params.containsKey("manualValue")) {
            Object val = params.get("manualValue");
            if (val instanceof BigDecimal) return (BigDecimal) val;
            if (val instanceof Number) return new BigDecimal(val.toString());
        }
        return null;
    }
}
