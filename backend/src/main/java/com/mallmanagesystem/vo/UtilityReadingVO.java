package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UtilityReadingVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long meterId;
    private String meterCode;
    private String meterName;
    private String meterType;
    private String meterUsage;

    private String readingMonth;
    private BigDecimal previousReading;
    private BigDecimal currentReading;
    private BigDecimal usageAmount;
    private BigDecimal multiplier;
    private BigDecimal unitPrice;
    private BigDecimal feeAmount;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;
    private String shopCode;
    private String shopName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    private String contractNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    private String merchantName;

    private String readingSource;
    private LocalDateTime readingTime;
    private String reader;

    private Integer isAbnormal;
    private String abnormalReason;
    private String status;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long monthlyFeeId;

    private String remark;
    private LocalDateTime createTime;
    private String createBy;
}
