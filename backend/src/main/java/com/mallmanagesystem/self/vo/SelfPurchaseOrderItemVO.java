package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseOrderItemVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String productCode;
    private BigDecimal retailPrice;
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
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    private Integer receivedQty;
}
