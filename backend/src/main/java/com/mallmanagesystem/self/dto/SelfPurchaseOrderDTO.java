package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.util.List;

@Data
public class SelfPurchaseOrderDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String orderNo;
    private Long contractId;
    private String contractNo;
    private Long supplierId;
    private String supplierName;
    private String orderType;
    private Long warehouseId;
    private String expectedArrivalDate;
    private String remark;
    private List<SelfPurchaseOrderItemDTO> items;
}
