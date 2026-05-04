package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfTransferQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private Long sourceWarehouseId;
    private Long targetWarehouseId;
    private String status;
    private String startDate;
    private String endDate;
}
