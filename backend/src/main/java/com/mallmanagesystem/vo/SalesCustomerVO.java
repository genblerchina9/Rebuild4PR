package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesCustomerVO {

    private String period;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Integer orderCount;
    private BigDecimal avgUnitPrice;
    private BigDecimal unitPerCustomer;
    private BigDecimal salesAmount;
    private BigDecimal netQty;
}
