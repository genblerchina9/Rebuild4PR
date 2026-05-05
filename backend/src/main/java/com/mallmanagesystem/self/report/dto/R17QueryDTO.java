package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R17QueryDTO {
    private Long warehouseId;
    private Long skuId;
    private String startDate;
    private String endDate;
    private String groupBy = "DAY";
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
