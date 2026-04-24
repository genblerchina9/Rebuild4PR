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
 * 运营经理 KPI 计算器 (6 indicators)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OperationKpiCalculator implements KpiCalculator {

    private final ReportMapper reportMapper;

    private static final String ROLE_KEY = "operation_manager";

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

        // 1. 销售达标率
        Map<String, Object> complianceStats = reportMapper.selectSalesComplianceStats(startDate, endDate);
        int compliantCount = toInt(complianceStats.get("compliantCount"));
        int totalCount = toInt(complianceStats.get("totalCount"));
        BigDecimal complianceRate = percentage(compliantCount, totalCount);
        indicators.add(buildIndicator("sales_compliance_rate", "销售达标率",
                complianceRate, "%", "merchant_sales_report"));

        // 2. 坪效均值
        BigDecimal avgEff = reportMapper.selectAvgEfficiency(startDate, endDate);
        indicators.add(buildIndicator("avg_efficiency", "坪效均值",
                nullSafe(avgEff), "元/㎡", "merchant_sales_report"));

        // 3. 销售环比增长率
        String[] prevRange = resolvePreviousRange(periodType, year, month);
        BigDecimal growthRate = reportMapper.selectSalesGrowthRate(
                startDate, endDate, prevRange[0], prevRange[1]);
        indicators.add(buildIndicator("sales_growth_rate", "销售环比增长率",
                nullSafe(growthRate), "%", "merchant_sales_report"));

        // 4. 异动处理率
        Map<String, Object> anomalyStats = reportMapper.selectAnomalyHandlingStats(startDate, endDate);
        int handledAnomaly = toInt(anomalyStats.get("handledAnomalies"));
        int totalAnomaly = toInt(anomalyStats.get("totalAnomalies"));
        BigDecimal anomalyRate = percentage(handledAnomaly, totalAnomaly);
        indicators.add(buildIndicator("anomaly_handling_rate", "异动处理率",
                anomalyRate, "%", "merchant_anomaly"));

        // 5. 开业完成率
        Map<String, Object> openingStats = reportMapper.selectOpeningCompletionStats(startDate, endDate);
        int openedCount = toInt(openingStats.get("completedRenovations"));
        int totalOpening = toInt(openingStats.get("totalRenovations"));
        BigDecimal openingRate = percentage(openedCount, totalOpening);
        indicators.add(buildIndicator("opening_completion_rate", "开业完成率",
                openingRate, "%", "merchant_opening"));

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

    private String[] resolvePreviousRange(String periodType, Integer year, Integer month) {
        int prevMonth;
        int prevYear;
        if ("QUARTER".equals(periodType)) {
            prevMonth = month - 3;
            prevYear = year;
            if (prevMonth <= 0) {
                prevMonth += 12;
                prevYear--;
            }
        } else {
            prevMonth = month - 1;
            prevYear = year;
            if (prevMonth == 0) {
                prevMonth = 12;
                prevYear--;
            }
        }
        return resolveDateRange(periodType, prevYear, prevMonth);
    }

    private String pad(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    private BigDecimal nullSafe(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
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
}
