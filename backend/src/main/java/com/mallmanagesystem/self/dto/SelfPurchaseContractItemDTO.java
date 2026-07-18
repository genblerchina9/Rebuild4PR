package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseContractItemDTO {
    private Long id;
    private Long productId;
    private String productCode;
    private String skuCode;
    private String productName;
    private String specification;
    private String unit;
    private BigDecimal retailPrice;
    private BigDecimal taxInclusivePrice;
    private BigDecimal taxExclusivePrice;
    private BigDecimal wholesalePrice;
    private BigDecimal taxRate;
    private BigDecimal amount;
    private String remark;
    private Integer sortOrder;
}
