package com.mallmanagesystem.self.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class SelfSalesOrderItemDTO {
    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal discountRate; // 100=原价, 85=85折
    private BigDecimal taxRate;
}
