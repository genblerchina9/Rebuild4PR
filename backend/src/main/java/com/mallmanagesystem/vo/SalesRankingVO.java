package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesRankingVO {

    private Integer rank;
    private String dimensionType;
    private Long dimensionId;
    private String dimensionName;
    private BigDecimal salesAmount;
    private BigDecimal netSalesAmount;
    private BigDecimal salesQty;
    private BigDecimal avgUnitPrice;
    private BigDecimal grossProfit;
    private BigDecimal grossProfitMargin;
    private BigDecimal contribution;
    private BigDecimal yoyRate;
    private BigDecimal sqmEfficiency;
    private BigDecimal area;
}
