package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentWriteOffVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paymentRecordId;
    private BigDecimal totalPaymentAmount;
    private BigDecimal totalWriteOffAmount;
    private BigDecimal remainingAmount;
    private Boolean fullyWrittenOff;
}