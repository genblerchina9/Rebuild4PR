package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售额统计VO
 */
@Data
public class SalesStatisticsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当月销售额 */
    private BigDecimal monthlySales;

    /** 当月环比增长率 */
    private BigDecimal momGrowth;

    /** 当年累计销售额 */
    private BigDecimal yearlySales;

    /** 去年同期销售额 */
    private BigDecimal samePeriodLastYear;

    /** 同比增长率 */
    private BigDecimal yoyGrowth;

    /** 上报铺位数 */
    private Integer reportedShopCount;

    /** 月度趋势（近12个月） */
    private List<MonthlyTrend> monthlyTrends;

    /** 各业态销售额分布 */
    private List<BusinessTypeSales> salesByBusinessType;

    /** 销售额TOP10铺位 */
    private List<ShopSales> topShops;

    /** 销售额TOP10品牌 */
    private List<BrandSales> topBrands;

    @Data
    public static class MonthlyTrend implements Serializable {
        private static final long serialVersionUID = 1L;
        private String yearMonth;
        private BigDecimal salesAmount;
        private BigDecimal growthRate;
    }

    @Data
    public static class BusinessTypeSales implements Serializable {
        private static final long serialVersionUID = 1L;
        private String businessType;
        private String businessTypeName;
        private BigDecimal salesAmount;
        private BigDecimal salesRatio;
    }

    @Data
    public static class ShopSales implements Serializable {
        private static final long serialVersionUID = 1L;
        private String shopName;
        private String shopCode;
        private String floorName;
        private String merchantName;
        private String brandName;
        private BigDecimal salesAmount;
    }

    @Data
    public static class BrandSales implements Serializable {
        private static final long serialVersionUID = 1L;
        private String brandName;
        private String businessType;
        private Integer shopCount;
        private BigDecimal salesAmount;
    }
}
