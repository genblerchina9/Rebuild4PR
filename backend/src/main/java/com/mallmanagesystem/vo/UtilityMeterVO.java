package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class UtilityMeterVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String meterCode;
    private String meterName;
    private String meterType;
    private String meterUsage;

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

    @JsonSerialize(using = ToStringSerializer.class)
    private Long buildingId;
    private String buildingName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;
    private String floorName;

    private BigDecimal multiplier;
    private BigDecimal initialReading;
    private BigDecimal unitPrice;
    private String unit;

    private String shareMethod;
    private String shareScope;

    private String status;
    private LocalDate installDate;
    private String remark;

    private LocalDateTime createTime;
    private String createBy;

    /** 最近一次抄表读数（供前端展示） */
    private BigDecimal lastReading;
    /** 最近一次抄表月份 */
    private String lastReadingMonth;
}
