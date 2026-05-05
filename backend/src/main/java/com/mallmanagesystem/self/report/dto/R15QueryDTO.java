package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R15QueryDTO {
    private Long warehouseId;
    private String startDate;
    private String endDate;
    private String groupBy = "SKU";
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
