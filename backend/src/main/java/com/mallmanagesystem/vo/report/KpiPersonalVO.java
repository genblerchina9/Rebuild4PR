package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 个人KPI VO
 */
@Data
public class KpiPersonalVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private Long userId;

    /** 用户名 */
    private String userName;

    /** 角色名称 */
    private String roleName;

    /** 考核周期 */
    private String period;

    /** 周期类型 */
    private String periodType;

    /** 综合达成率 */
    private Double overallRate;

    /** 指标列表 */
    private List<KpiIndicatorVO> indicators;
}
