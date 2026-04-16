package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 招商进度总览VO
 */
@Data
public class LeasingProgressVO implements Serializable {

    private static final long serialVersionUID = 1L;

    // KPI卡片
    private Integer totalShops;
    private BigDecimal totalGLA;
    private BigDecimal signedArea;
    private BigDecimal signRate;
    private BigDecimal openedArea;
    private BigDecimal openRate;
    private Integer activeIntentions;
    private Integer monthNewContracts;

    // 增强指标
    private BigDecimal remainingRentableArea;
    private Integer vacantShopCount;
    private BigDecimal avgSigningCycleDays;

    // 各状态分布
    private List<StatusCount> progressDistribution;

    // 各楼层签约率
    private List<FloorSignRate> floorSignRates;

    // 各业态签约情况
    private List<BusinessTypeSign> businessTypeSigns;

    @Data
    public static class StatusCount implements Serializable {
        private static final long serialVersionUID = 1L;
        private String status;
        private Integer count;
    }

    @Data
    public static class FloorSignRate implements Serializable {
        private static final long serialVersionUID = 1L;
        private String floorName;
        private BigDecimal signRate;
        private Integer total;
        private Integer signed;
    }

    @Data
    public static class BusinessTypeSign implements Serializable {
        private static final long serialVersionUID = 1L;
        private String businessType;
        private Integer total;
        private Integer signed;
        private Integer unsigned;
    }
}
