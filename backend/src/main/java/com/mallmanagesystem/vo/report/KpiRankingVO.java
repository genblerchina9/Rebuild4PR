package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * KPI排名VO
 */
@Data
public class KpiRankingVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 排名 */
    private Integer rank;

    /** 用户ID */
    private Long userId;

    /** 用户名 */
    private String userName;

    /** 综合达成率 */
    private Double overallRate;

    /** 核心指标值 */
    private BigDecimal coreIndicatorValue;

    /** 核心指标名称 */
    private String coreIndicatorName;
}
