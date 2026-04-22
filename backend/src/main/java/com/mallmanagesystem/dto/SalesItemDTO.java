package com.mallmanagesystem.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 销售商品明细DTO
 */
@Data
public class SalesItemDTO {

    /** 商品ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;

    /** SKU ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    /** 单价 */
    private BigDecimal unitPrice;

    /** 数量 */
    private Integer quantity;

    /** 折扣率（100=原价，85=85折） */
    private BigDecimal discountRate;
}
