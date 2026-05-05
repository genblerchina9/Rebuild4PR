package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R13RealtimeInventoryVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal qty;
    private BigDecimal avgCost;
    private BigDecimal totalCost;
    private Integer safetyStock;
    private BigDecimal safetyStockDiff;
    private Integer batchCount;
}
