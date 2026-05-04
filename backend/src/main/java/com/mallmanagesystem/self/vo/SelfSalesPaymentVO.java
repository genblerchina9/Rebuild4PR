package com.mallmanagesystem.self.vo;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SelfSalesPaymentVO {
    private String paymentMethodCode;
    private String paymentMethodName;
    private BigDecimal amount;
}
