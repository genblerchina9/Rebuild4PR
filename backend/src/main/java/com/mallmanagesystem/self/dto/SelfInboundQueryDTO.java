package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfInboundQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private Long supplierId;
    private Long warehouseId;
    private Long storeId;
    private Long deptId;
    private String orderType;
    private String status;
    private String startDate;
    private String endDate;
}
