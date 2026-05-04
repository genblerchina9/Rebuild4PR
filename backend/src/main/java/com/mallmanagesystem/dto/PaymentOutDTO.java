package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentOutDTO {
    private Long partnerId;
    private String paymentDate;
    private String paymentMethod;
    private String bankReceiptNo;
    private BigDecimal totalAmount;
    private BigDecimal taxRate;
    private Long deptId;
    private String remark;
}