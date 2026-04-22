package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.mapper.ContractMonthlyFeeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 收入达成率计算器
 * 实际收入 / 目标收入 * 100
 * 这里返回实际收入总额，达成率由SnapshotService计算
 */
@Component
@RequiredArgsConstructor
public class FinanceIncomeAchievementCalculator implements KpiCalculator {

    private final ContractMonthlyFeeMapper contractMonthlyFeeMapper;

    @Override
    public String getIndicatorCode() {
        return "FINANCE_INCOME_ACHIEVEMENT";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<ContractMonthlyFee> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(ContractMonthlyFee::getYearMonth, periodStart.substring(0, 7))
               .le(ContractMonthlyFee::getYearMonth, periodEnd.substring(0, 7));
        List<ContractMonthlyFee> fees = contractMonthlyFeeMapper.selectList(wrapper);

        BigDecimal totalIncome = BigDecimal.ZERO;
        for (ContractMonthlyFee fee : fees) {
            if (fee.getActualAmount() != null) {
                totalIncome = totalIncome.add(fee.getActualAmount());
            }
        }
        return totalIncome;
    }
}
