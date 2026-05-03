package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 物业工单效率报表VO
 */
@Data
public class WorkOrderEfficiencyVO {

    /** 平均响应时长(分钟，从创建到接单) */
    private BigDecimal avgResponseMinutes;

    /** 平均处理时长(小时，从接单到完成) */
    private BigDecimal avgHandlingHours;

    /** 响应率(%) */
    private BigDecimal responseRate;

    /** 完成率(%) */
    private BigDecimal completionRate;

    /** 超时工单数 */
    private Integer overdueCount;

    /** 超时率(%) */
    private BigDecimal overdueRate;

    /** 平均处理时长同比（百分点变化） */
    private BigDecimal avgHandlingHoursYoy;

    /** 近30天每日工单创建趋势 */
    private List<DailyTrend> dailyTrends;

    /** 各部门处理情况 */
    private List<DeptPerformance> deptPerformance;

    @Data
    public static class DailyTrend {
        private String date;
        private Integer createdCount;
        private Integer completedCount;
    }

    @Data
    public static class DeptPerformance {
        private String deptName;
        private Integer totalCount;
        private Integer completedCount;
        private BigDecimal avgHandlingHours;
        private BigDecimal completionRate;
    }
}
