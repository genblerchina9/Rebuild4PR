package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 招商统计数据VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-03
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantStatisticsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 总面积（平方米）
     */
    private BigDecimal totalArea;

    /**
     * 已租面积（平方米）
     */
    private BigDecimal rentedArea;

    /**
     * 空置面积（平方米）
     */
    private BigDecimal vacantArea;

    /**
     * 出租率（0-1之间的小数）
     */
    private BigDecimal leaseRate;

    /**
     * 招商进度分布
     */
    private List<DistributionItem> progressDistribution;

    /**
     * 业态分布
     */
    private List<DistributionItem> businessTypeDistribution;

    /**
     * 各楼层出租率
     */
    private List<FloorLeaseRate> floorLeaseRates;

    /**
     * 分布项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DistributionItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 名称
         */
        private String name;

        /**
         * 数量
         */
        private Integer value;

        /**
         * 颜色
         */
        private String color;
    }

    /**
     * 楼层出租率
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FloorLeaseRate implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 楼层名称
         */
        private String floor;

        /**
         * 出租率（百分比值，如85.5）
         */
        private BigDecimal rate;
    }
}
