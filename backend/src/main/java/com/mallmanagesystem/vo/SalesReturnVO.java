package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesReturnVO {

    private String period;
    private Long partnerId;
    private String partnerName;
    private Long brandId;
    private String brandName;
    private Long skuId;
    private String productName;
    private BigDecimal returnQty;
    private BigDecimal returnAmount;
    private BigDecimal returnTax;
    private BigDecimal salesAmount;
    private BigDecimal returnRate;
    private String returnReason;
}
