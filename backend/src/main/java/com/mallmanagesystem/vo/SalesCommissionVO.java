package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesCommissionVO {

    private String period;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Long floorId;
    private String floorName;
    private Long deptId;
    private String deptName;

    private BigDecimal commissionRate;
    private BigDecimal commissionAmount;
    private BigDecimal salesAmount;
    private BigDecimal returnAmount;
    private BigDecimal netSalesAmount;
    private BigDecimal grossProfit;
    private Integer orderCount;
}
