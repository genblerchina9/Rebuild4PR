package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfCostAdjustmentDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private Long warehouseId;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private String sourceType;
    private Long sourceId;
    private BigDecimal originalCost;
    private BigDecimal actualCost;
    private Integer qty;
    private String remark;
}
