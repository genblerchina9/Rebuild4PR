package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.util.List;

@Data
public class SelfInboundDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String inboundNo;
    private Long orderId;
    private String orderNo;
    private Long contractId;
    private Long supplierId;
    private String supplierName;
    private Long warehouseId;
    private String inboundDate;
    private String remark;
    private List<SelfInboundItemDTO> items;
}
