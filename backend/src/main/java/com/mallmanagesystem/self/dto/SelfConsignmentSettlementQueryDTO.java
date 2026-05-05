package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfConsignmentSettlementQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Long supplierId;
    private String settlementMonth;
    private String status;
}
