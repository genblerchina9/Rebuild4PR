package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfInventoryLossDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private Long warehouseId;
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private String lossType;
    private Long sourceId;
    private String lossDate;
    private Integer qty;
    private BigDecimal unitCost;
    private String remark;
}
