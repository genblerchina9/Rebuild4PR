package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfTransferDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private Long sourceWarehouseId;
    private Long targetWarehouseId;
    private String transferDate;
    private BigDecimal transferFee;
    private String remark;
    private List<SelfTransferItemDTO> items;
}
