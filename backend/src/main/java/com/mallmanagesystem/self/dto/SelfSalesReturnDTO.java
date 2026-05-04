package com.mallmanagesystem.self.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfSalesReturnDTO {
    private Long originalRecordId;
    private List<SelfSalesReturnItemDTO> items;
    private String remark;

    @Data
    public static class SelfSalesReturnItemDTO {
        private Long skuId;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal taxRate;
    }
}
