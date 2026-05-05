package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R18QueryDTO {
    private Long supplierId;
    private String startDate;
    private String endDate;
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
