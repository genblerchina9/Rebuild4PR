package com.mallmanagesystem.self.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SelfSalesPaymentDTO {
    private String paymentMethodCode;
    private String paymentMethodName;
    private BigDecimal amount;
}
