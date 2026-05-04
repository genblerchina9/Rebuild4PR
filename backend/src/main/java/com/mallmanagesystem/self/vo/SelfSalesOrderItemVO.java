package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class SelfSalesOrderItemVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String productName;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal discountRate;
    private BigDecimal discountAmount;
    private BigDecimal subtotal;
    private BigDecimal taxRate;
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private BigDecimal costAmount;
    private BigDecimal totalCost;
    private String costingMethodUsed;
    private String batchNo;
    private Integer rowNo;
}
