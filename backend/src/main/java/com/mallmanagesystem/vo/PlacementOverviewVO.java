package com.mallmanagesystem.vo;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 模拟落位概览统计VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
@Data
@Builder
public class PlacementOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 铺位总数
     */
    private Integer totalShops;

    /**
     * 已落位数量
     */
    private Integer placedShops;

    /**
     * 落位率(%)
     */
    private BigDecimal placementRate;

    /**
     * 按业态统计
     */
    private List<BusinessTypePlacement> byBusinessType;

    /**
     * 按业态统计的落位信息
     */
    @Data
    @Builder
    public static class BusinessTypePlacement implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 业态名称
         */
        private String businessTypeName;

        /**
         * 该业态铺位总数
         */
        private Integer total;

        /**
         * 该业态已落位数量
         */
        private Integer placed;

        /**
         * 该业态落位率(%)
         */
        private BigDecimal rate;
    }
}
