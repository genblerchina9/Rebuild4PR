package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R19QueryDTO {
    private Long supplierId;
    private String settlementMonth;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
