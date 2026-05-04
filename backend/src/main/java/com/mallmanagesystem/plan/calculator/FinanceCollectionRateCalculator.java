package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.mapper.BillMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * 收缴率计算器
 * 已收金额 / 应收金额 * 100
 */
@Component
@RequiredArgsConstructor
public class FinanceCollectionRateCalculator implements KpiCalculator {

    private final BillMapper billMapper;

    @Override
    public String getIndicatorCode() {
        return "FINANCE_COLLECTION_RATE";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(Bill::getYearMonth, periodStart.substring(0, 7))
               .le(Bill::getYearMonth, periodEnd.substring(0, 7));
        List<Bill> fees = billMapper.selectList(wrapper);

        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        for (Bill fee : fees) {
            if (fee.getOriginalAmount() != null) totalDue = totalDue.add(fee.getOriginalAmount());
            if (fee.getPaidAmount() != null) totalPaid = totalPaid.add(fee.getPaidAmount());
        }

        if (totalDue.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return totalPaid.multiply(new BigDecimal("100")).divide(totalDue, 2, RoundingMode.HALF_UP);
    }
}
