package com.mallmanagesystem.kpi;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 财务经理 KPI 计算器 (6 indicators)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FinanceKpiCalculator implements KpiCalculator {

    private final ReportMapper reportMapper;

    private static final String ROLE_KEY = "finance_manager";

    @Override
    public String getRoleKey() {
        return ROLE_KEY;
    }

    @Override
    public List<KpiIndicatorVO> calculate(Long userId, String username,
                                          String periodType, Integer year, Integer month) {
        String[] dateRange = resolveDateRange(periodType, year, month);
        String startDate = dateRange[0];
        String endDate = dateRange[1];

        List<KpiIndicatorVO> indicators = new ArrayList<KpiIndicatorVO>();

        // 1. 收缴率
        Map<String, Object> collectionStats = reportMapper.selectCollectionStats(startDate, endDate);
        BigDecimal totalPaid = toBigDecimal(collectionStats.get("totalPaid"));
        BigDecimal totalPlan = toBigDecimal(collectionStats.get("totalPlan"));
        BigDecimal collectionRate = safeDivide(totalPaid, totalPlan);
        indicators.add(buildIndicator("collection_rate", "收缴率",
                collectionRate, "%", "merchant_bill"));

        // 2. 欠租处理率
        Map<String, Object> overdueStats = reportMapper.selectOverdueHandlingStats(startDate, endDate);
        int handledOverdue = toInt(overdueStats.get("handledOverdue"));
        int totalOverdue = toInt(overdueStats.get("totalOverdue"));
        BigDecimal overdueRate = percentage(handledOverdue, totalOverdue);
        indicators.add(buildIndicator("overdue_handling_rate", "欠租处理率",
                overdueRate, "%", "merchant_bill"));

        // 3. 费用生成及时率
        Map<String, Object> feeStats = reportMapper.selectFeeGenerationStats(year, month);
        int generatedContracts = toInt(feeStats.get("generatedContracts"));
        int expectedContracts = toInt(feeStats.get("expectedContracts"));
        BigDecimal feeRate = percentage(generatedContracts, expectedContracts);
        indicators.add(buildIndicator("fee_generation_rate", "费用生成及时率",
                feeRate, "%", "merchant_monthly_fee"));

        // 4. 租金收入达成率
        Map<String, Object> revenueStats = reportMapper.selectRevenueAchievementStats(startDate, endDate);
        BigDecimal actualRevenue = toBigDecimal(revenueStats.get("actualRevenue"));
        BigDecimal targetRevenue = toBigDecimal(revenueStats.get("targetRevenue"));
        BigDecimal revenueRate = safeDivide(actualRevenue, targetRevenue);
        indicators.add(buildIndicator("revenue_achievement", "租金收入达成率",
                revenueRate, "%", "merchant_bill"));

        // 5. 保证金收缴率
        Map<String, Object> depositStats = reportMapper.selectDepositCollectionStats(startDate, endDate);
        BigDecimal totalReceived = toBigDecimal(depositStats.get("totalReceived"));
        BigDecimal totalRequired = toBigDecimal(depositStats.get("totalRequired"));
        BigDecimal depositRate = safeDivide(totalReceived, totalRequired);
        indicators.add(buildIndicator("deposit_collection_rate", "保证金收缴率",
                depositRate, "%", "merchant_bill"));

        return indicators;
    }

    // ========== helpers ==========

    private KpiIndicatorVO buildIndicator(String key, String name,
                                          BigDecimal value, String unit, String dataSource) {
        KpiIndicatorVO vo = new KpiIndicatorVO();
        vo.setIndicatorKey(key);
        vo.setIndicatorName(name);
        vo.setActualValue(value);
        vo.setUnit(unit);
        vo.setDataSource(dataSource);
        return vo;
    }

    private String[] resolveDateRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int qStart = ((month - 1) / 3) * 3 + 1;
            int qEnd = qStart + 2;
            String lastDay = String.valueOf(LocalDate.of(year, qEnd, 1).lengthOfMonth());
            return new String[]{
                    year + "-" + pad(qStart) + "-01",
                    year + "-" + pad(qEnd) + "-" + lastDay + " 23:59:59"
            };
        }
        int lastDay = LocalDate.of(year, month, 1).lengthOfMonth();
        return new String[]{
                year + "-" + pad(month) + "-01",
                year + "-" + pad(month) + "-" + pad(lastDay) + " 23:59:59"
        };
    }

    private String pad(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    private int toInt(Object val) {
        if (val == null) {
            return 0;
        }
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return 0;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        if (val instanceof Number) {
            return new BigDecimal(val.toString());
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal percentage(int part, int total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(part)
                .multiply(new BigDecimal("100"))
                .divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal safeDivide(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return numerator.multiply(new BigDecimal("100"))
                .divide(denominator, 2, RoundingMode.HALF_UP);
    }
}
