package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 物业工单分布报表VO
 */
@Data
public class WorkOrderDistributionVO {

    /** 按状态分布 */
    private List<DimensionCount> byStatus;

    /** 按优先级分布 */
    private List<DimensionCount> byPriority;

    /** 按工单类型分布 */
    private List<DimensionCount> byOrderType;

    /** 按来源分布 */
    private List<DimensionCount> bySource;

    /** 按楼栋分布 */
    private List<DimensionCount> byBuilding;

    @Data
    public static class DimensionCount {
        private String name;
        private Integer count;
        private BigDecimal ratio;
    }
}
