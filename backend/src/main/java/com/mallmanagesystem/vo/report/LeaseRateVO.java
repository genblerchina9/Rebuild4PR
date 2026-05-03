package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 出租率分析VO
 */
@Data
public class LeaseRateVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private Integer totalShops;
    private Integer rentedShops;
    private BigDecimal totalArea;
    private BigDecimal rentedArea;
    private BigDecimal vacantArea;
    private BigDecimal leaseRate;

    /** 环比变化（百分点） */
    private BigDecimal momChange;
}
