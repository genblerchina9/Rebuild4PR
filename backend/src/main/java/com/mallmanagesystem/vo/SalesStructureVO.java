package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SalesStructureVO {

    private Long floorId;
    private String floorName;
    private Long categoryId;
    private String categoryName;
    private BigDecimal salesAmount;
    private BigDecimal salesProportion;
    private BigDecimal sqmEfficiency;
    private Integer merchantCount;
    private BigDecimal yoyRate;
}
