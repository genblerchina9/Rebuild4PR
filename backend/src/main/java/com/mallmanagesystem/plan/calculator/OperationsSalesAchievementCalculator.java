package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.mapper.MerchantSalesReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 销售额达成率计算器
 * 统计已审核通过的销售金额，达成率由SnapshotService根据目标值计算
 */
@Component
@RequiredArgsConstructor
public class OperationsSalesAchievementCalculator implements KpiCalculator {

    private final MerchantSalesReportMapper merchantSalesReportMapper;

    @Override
    public String getIndicatorCode() {
        return "OPERATIONS_SALES_ACHIEVEMENT";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<MerchantSalesReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantSalesReport::getStatus, "APPROVED")
               .ge(MerchantSalesReport::getReportMonth, periodStart.substring(0, 7))
               .le(MerchantSalesReport::getReportMonth, periodEnd.substring(0, 7));
        List<MerchantSalesReport> reports = merchantSalesReportMapper.selectList(wrapper);

        BigDecimal totalSales = BigDecimal.ZERO;
        for (MerchantSalesReport report : reports) {
            if (report.getSalesAmount() != null) {
                totalSales = totalSales.add(report.getSalesAmount());
            }
        }
        return totalSales;
    }
}
