package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GuaranteeTrackingVO {

    private String yearMonth;
    private Long contractId;
    private Long merchantId;
    private String merchantName;
    private String brandName;

    private BigDecimal guaranteedSales;
    private BigDecimal actualSales;
    private BigDecimal shortfall;
    private Boolean guaranteeMet;
    private BigDecimal commissionRate;
    private BigDecimal totalCommission;
    private Boolean periodSettled;
    private Boolean cumulativeSettled;

    /** 连续未达月数（Service 层计算） */
    private Integer consecutiveMisses;
}
