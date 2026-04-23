package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * KPI指标VO
 */
@Data
public class KpiIndicatorVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 指标键 */
    private String indicatorKey;

    /** 指标名称 */
    private String indicatorName;

    /** 目标值 */
    private BigDecimal targetValue;

    /** 实际值 */
    private BigDecimal actualValue;

    /** 达成率 */
    private Double achievementRate;

    /** 单位 */
    private String unit;

    /** 状态：GREEN/WARNING/RED */
    private String status;

    /** 数据来源 */
    private String dataSource;
}
