package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售坪效分析VO
 */
@Data
public class SalesEfficiencyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 总销售额 */
    private BigDecimal totalSales;

    /** 总已租面积 */
    private BigDecimal totalRentedArea;

    /** 整体坪效 */
    private BigDecimal overallEfficiency;

    /** 环比增长率 */
    private BigDecimal momGrowth;

    /** 同比增长率 */
    private BigDecimal yoyGrowth;

    /** 业态销售额分布 */
    private List<BusinessTypeSales> salesByBusinessType;

    /** 坪效TOP10 */
    private List<ShopEfficiency> topShops;

    /** 坪效末10 */
    private List<ShopEfficiency> bottomShops;

    /** 月度销售趋势 */
    private List<MonthlySalesTrend> monthlyTrend;

    @Data
    public static class BusinessTypeSales implements Serializable {
        private static final long serialVersionUID = 1L;
        private String businessType;
        private BigDecimal salesAmount;
        private BigDecimal salesRatio;
        private BigDecimal avgEfficiency;
        private Integer shopCount;
    }

    @Data
    public static class ShopEfficiency implements Serializable {
        private static final long serialVersionUID = 1L;
        private String shopName;
        private String floorName;
        private String merchantName;
        private String brandName;
        private String businessType;
        private BigDecimal salesAmount;
        private BigDecimal area;
        private BigDecimal efficiency;
    }

    @Data
    public static class MonthlySalesTrend implements Serializable {
        private static final long serialVersionUID = 1L;
        private String yearMonth;
        private BigDecimal totalSales;
        private BigDecimal avgEfficiency;
    }
}
