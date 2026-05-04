package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfInventoryLossQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private Long warehouseId;
    private String lossType;
    private String status;
    private String startDate;
    private String endDate;
}
