package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfStocktakingItemVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long stocktakingId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private Integer systemQty;
    private Integer actualQty;
    private Integer diffQty;
    private BigDecimal unitCost;
    private BigDecimal diffAmount;
}
