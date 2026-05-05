package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R15TurnoverVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String productName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private BigDecimal totalCostOfSales;
    private BigDecimal avgInventory;
    private BigDecimal turnoverRate;
    private BigDecimal turnoverDays;
    private String status;
}
