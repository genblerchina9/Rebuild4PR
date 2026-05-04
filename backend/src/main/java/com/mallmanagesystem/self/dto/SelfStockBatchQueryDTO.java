package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfStockBatchQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Long warehouseId;
    private Long skuId;
    private String batchNo;
    private String status;
}
