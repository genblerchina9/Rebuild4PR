package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesTrendVO {

    private String period;
    private BigDecimal salesAmount;
    private BigDecimal returnAmount;
    private BigDecimal netSalesAmount;
    private BigDecimal grossProfit;
    private Integer orderCount;
    private BigDecimal prevSalesAmount;
    private BigDecimal yoyRate;
    private BigDecimal momRate;
    private BigDecimal ytdAmount;
}
