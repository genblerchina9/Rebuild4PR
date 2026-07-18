package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfPaymentQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private String status;
}
