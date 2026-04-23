package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * KPI总览VO（管理端）
 */
@Data
public class KpiOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 考核周期 */
    private String period;

    /** 周期类型 */
    private String periodType;

    /** 角色汇总列表 */
    private List<RoleSummary> roleSummaries;

    /** 角色汇总 */
    @Data
    public static class RoleSummary implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 角色键 */
        private String roleKey;

        /** 角色名称 */
        private String roleName;

        /** 综合达成率 */
        private Double overallRate;

        /** 核心指标列表 */
        private List<CoreIndicator> coreIndicators;

        /** 团队人数 */
        private Integer teamSize;

        /** 达标人数 */
        private Integer teamPassed;

        /** 最佳绩效人 */
        private String bestPerformer;

        /** 最佳达成率 */
        private Double bestRate;
    }

    /** 核心指标 */
    @Data
    public static class CoreIndicator implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 指标名称 */
        private String name;

        /** 指标值 */
        private BigDecimal value;

        /** 单位 */
        private String unit;
    }
}
