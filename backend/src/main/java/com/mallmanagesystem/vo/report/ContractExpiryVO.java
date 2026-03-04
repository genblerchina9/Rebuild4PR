package com.mallmanagesystem.vo.report;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 合同到期预警VO
 */
@Data
public class ContractExpiryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String contractNo;
    private String merchantName;
    private String brandName;
    private String assetName;
    private String floorName;
    private String businessTypeName;
    private BigDecimal leaseArea;
    private BigDecimal monthlyRent;
    private LocalDate contractStart;
    private LocalDate contractEnd;
    private Integer remainingDays;
    private String contractStatus;
}
