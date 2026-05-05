package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R14QueryDTO {
    private Long warehouseId;
    private Long skuId;
    private Integer agingDays = 90;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
