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
    private String skuBarcode;
    private Integer qty;
    private BigDecimal taxInclusivePrice;
    private BigDecimal taxExclusivePrice;
    private BigDecimal taxRate;
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    private String batchNo;
    private String inboundNo;
    private String inboundDate;
    private String deptName;
    private String warehouseName;
}
