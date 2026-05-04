package com.mallmanagesystem.self.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfSalesOrderDTO {
    private Long id;
    private Long warehouseId;
    private String transactionTime; // yyyy-MM-dd HH:mm:ss
    private List<SelfSalesOrderItemDTO> items;
    private List<SelfSalesPaymentDTO> payments;
    private String remark;
}
