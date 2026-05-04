package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseReturnItemVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long returnId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundItemId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private Integer qty;
    private BigDecimal unitPrice;
    private BigDecimal taxRate;
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    private String batchNo;
}
