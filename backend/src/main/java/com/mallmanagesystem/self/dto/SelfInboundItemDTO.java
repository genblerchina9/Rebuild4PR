package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfInboundItemDTO {
    private Long orderItemId;
    private Long skuId;
    private String skuCode;
    private String skuBarcode;
    private String skuName;
    private String specValues;
    private String purchaseUom;
    private BigDecimal conversionRate;
    private Integer qty;
    private Integer orderQty;
    private Integer orderSubQty;
    private Integer receivedSubQty;
    private Integer isGift;
    private BigDecimal taxInclusivePrice;
    private BigDecimal taxExclusivePrice;
    private BigDecimal retailPrice;
    private BigDecimal unitPrice;
    private BigDecimal taxRate;
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
}
