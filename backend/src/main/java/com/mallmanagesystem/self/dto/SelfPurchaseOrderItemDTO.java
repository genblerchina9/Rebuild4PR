package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseOrderItemDTO {
    private Long skuId;
    private String productCode;
    private String skuCode;
    private String skuName;
    private String specValues;
    private String purchaseUom;
    private BigDecimal conversionRate;
    private Integer baseQty;
    private Integer isGift;
    private Integer qty;
    private BigDecimal taxInclusivePrice;
    private BigDecimal taxExclusivePrice;
    private BigDecimal taxRate;
    private BigDecimal retailPrice;
}
