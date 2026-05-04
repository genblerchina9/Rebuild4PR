package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesDailyReportVO {

    private String period;
    private String businessMode;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Long floorId;
    private String floorName;
    private Long deptId;
    private String deptName;
    private Long shopId;

    private BigDecimal salesAmount;
    private BigDecimal salesTax;
    private BigDecimal returnAmount;
    private BigDecimal returnTax;
    private BigDecimal netSalesAmount;
    private BigDecimal netQty;
    private Integer orderCount;
    private BigDecimal avgUnitPrice;
    private BigDecimal commissionAmount;
    private BigDecimal grossProfit;
    private BigDecimal grossProfitMargin;

    /** R2 专用：同比/环比 */
    private BigDecimal yoyAmount;
    private BigDecimal yoyRate;
    private BigDecimal momAmount;
    private BigDecimal momRate;
}
