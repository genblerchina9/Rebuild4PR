package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfStockRealtimeQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private Long warehouseId;
    private Long skuId;
    private Long orgId;
    private Long deptId;
    private String status;
}
