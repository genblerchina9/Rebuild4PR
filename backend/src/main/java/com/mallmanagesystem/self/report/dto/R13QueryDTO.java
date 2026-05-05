package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R13QueryDTO {
    private Long warehouseId;
    private Long skuId;
    private String keyword;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
