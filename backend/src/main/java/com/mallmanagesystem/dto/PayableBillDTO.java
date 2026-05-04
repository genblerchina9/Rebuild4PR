package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class PayableBillDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String billSource;
    private Long partnerId;
    private String status;
    private Long deptId;
    private String startDate;
    private String endDate;
    private String keyword;
}