package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfStocktakingItemDTO {
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private Integer systemQty;
    private Integer actualQty;
    private BigDecimal unitCost;
}
