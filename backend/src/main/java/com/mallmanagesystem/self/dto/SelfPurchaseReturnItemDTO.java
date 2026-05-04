package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseReturnItemDTO {
    private Long inboundItemId;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private Integer qty;
    private BigDecimal unitPrice;
    private BigDecimal taxRate;
    private String batchNo;
}
