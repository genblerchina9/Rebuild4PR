package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("utility_meter_reading")
public class UtilityMeterReading implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("meter_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long meterId;

    @TableField("reading_month")
    private String readingMonth;

    @TableField("previous_reading")
    private BigDecimal previousReading;

    @TableField("current_reading")
    private BigDecimal currentReading;

    @TableField("usage_amount")
    private BigDecimal usageAmount;

    @TableField("multiplier")
    private BigDecimal multiplier;

    @TableField("unit_price")
    private BigDecimal unitPrice;

    @TableField("fee_amount")
    private BigDecimal feeAmount;

    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    @TableField("meter_type")
    private String meterType;

    @TableField("meter_usage")
    private String meterUsage;

    @TableField("reading_source")
    private String readingSource;

    @TableField("reading_time")
    private LocalDateTime readingTime;

    @TableField("reader")
    private String reader;

    @TableField("is_abnormal")
    private Integer isAbnormal;

    @TableField("abnormal_reason")
    private String abnormalReason;

    @TableField("status")
    private String status;

    @TableField("monthly_fee_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long monthlyFeeId;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField("remark")
    private String remark;
}
