package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 广告位经营概览报表VO
 */
@Data
public class AdvertisingOverviewVO {

    /** 广告位总数 */
    private Integer totalCount;

    /** 可用数 */
    private Integer availableCount;

    /** 已租数 */
    private Integer rentedCount;

    /** 维护中数 */
    private Integer maintenanceCount;

    /** 预留数 */
    private Integer reservedCount;

    /** 总面积(m²) */
    private BigDecimal totalArea;

    /** 可用面积(m²) */
    private BigDecimal availableArea;

    /** 总月租(元) */
    private BigDecimal totalMonthlyRent;

    /** 平均月租(元/m²) */
    private BigDecimal avgMonthlyRentPerArea;

    /** 可用率(%) */
    private BigDecimal availableRate;

    /** 已租率(%) */
    private BigDecimal rentedRate;

    /** 状态分布列表 */
    private List<StatusCount> statusDistribution;

    @Data
    public static class StatusCount {
        private String status;
        private String statusName;
        private Integer count;
        private BigDecimal area;
    }
}
