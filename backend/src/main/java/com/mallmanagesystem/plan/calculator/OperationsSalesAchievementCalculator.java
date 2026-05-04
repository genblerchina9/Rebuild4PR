package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.SalesRecordMapper;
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

    private final SalesRecordMapper salesRecordMapper;

    @Override
    public String getIndicatorCode() {
        return "OPERATIONS_SALES_ACHIEVEMENT";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SalesRecord::getStatus, "APPROVED")
               .ge(SalesRecord::getReportMonth, periodStart.substring(0, 7))
               .le(SalesRecord::getReportMonth, periodEnd.substring(0, 7));
        List<SalesRecord> reports = salesRecordMapper.selectList(wrapper);

        BigDecimal totalSales = BigDecimal.ZERO;
        for (SalesRecord report : reports) {
            if (report.getSalesAmount() != null) {
                totalSales = totalSales.add(report.getSalesAmount());
            }
        }
        return totalSales;
    }
}
