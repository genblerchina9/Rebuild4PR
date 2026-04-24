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
 * 物业主管 KPI 计算器 (6 indicators)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PropertyKpiCalculator implements KpiCalculator {

    private final ReportMapper reportMapper;

    private static final String ROLE_KEY = "property_supervisor";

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

        // 1. 工单完成数（全量）
        Integer completedCount = reportMapper.selectWorkOrderCompletedAll(startDate, endDate);
        indicators.add(buildIndicator("workorder_completed", "工单完成数",
                toBigDecimal(completedCount), "个", "property_work_order"));

        // 2. 工单完成率（全量）
        Map<String, Object> completionStats = reportMapper.selectWorkOrderCompletionAll(startDate, endDate);
        int completed = toInt(completionStats.get("completedCount"));
        int totalOrders = toInt(completionStats.get("totalCount"));
        BigDecimal completionRate = percentage(completed, totalOrders);
        indicators.add(buildIndicator("workorder_completion_rate", "工单完成率",
                completionRate, "%", "property_work_order"));

        // 3. 平均响应时长（全量）
        BigDecimal avgResponse = reportMapper.selectAvgResponseTimeAll(startDate, endDate);
        indicators.add(buildIndicator("avg_response_time", "平均响应时长",
                nullSafe(avgResponse), "分钟", "property_work_order"));

        // 4. 平均处理时长（全量）
        BigDecimal avgHandle = reportMapper.selectAvgHandleTimeAll(startDate, endDate);
        indicators.add(buildIndicator("avg_handle_time", "平均处理时长",
                nullSafe(avgHandle), "小时", "property_work_order"));

        // 5. 急单处理率（全量）
        Map<String, Object> urgentStats = reportMapper.selectUrgentCompletionAll(startDate, endDate);
        int urgentCompleted = toInt(urgentStats.get("completedOnTime"));
        int urgentTotal = toInt(urgentStats.get("totalUrgent"));
        BigDecimal urgentRate = percentage(urgentCompleted, urgentTotal);
        indicators.add(buildIndicator("urgent_completion_rate", "急单处理率",
                urgentRate, "%", "property_work_order"));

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

    private BigDecimal toBigDecimal(Integer val) {
        return val == null ? BigDecimal.ZERO : new BigDecimal(val);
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

    private BigDecimal percentage(int part, int total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(part)
                .multiply(new BigDecimal("100"))
                .divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);
    }
}
