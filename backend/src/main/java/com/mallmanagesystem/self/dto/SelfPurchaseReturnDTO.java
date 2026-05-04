package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.util.List;

@Data
public class SelfPurchaseReturnDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String returnNo;
    private Long inboundId;
    private Long contractId;
    private Long supplierId;
    private String supplierName;
    private Long warehouseId;
    private String returnDate;
    private String returnReason;
    private String remark;
    private List<SelfPurchaseReturnItemDTO> items;
}
