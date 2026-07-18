package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SelfPaymentVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String paymentNo;
    private String partnerName;
    private BigDecimal amount;
    private String paymentMethod;
    private String status;
    private LocalDate applyDate;
    private String applicantName;
}
