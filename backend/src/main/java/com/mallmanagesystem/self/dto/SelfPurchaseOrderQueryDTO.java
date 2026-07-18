package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfPurchaseOrderQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private Long contractId;
    private Long supplierId;
    private Long deptId;
    private String status;
    private String orderType;
}
