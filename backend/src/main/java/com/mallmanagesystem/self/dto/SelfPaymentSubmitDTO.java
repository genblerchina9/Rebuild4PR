package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfPaymentSubmitDTO {
    private Long billId;
    private Long supplierId;
    private BigDecimal amount;
    private String paymentMethod;
    private String paymentDate;
    private String bankReceiptNo;
    private String remark;
}
