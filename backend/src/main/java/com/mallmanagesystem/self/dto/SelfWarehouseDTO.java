package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfWarehouseDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String warehouseCode;
    private String warehouseName;
    private String warehouseType;
    private Long managerId;
    private String managerName;
    private String address;
    private BigDecimal area;
    private Integer status;
    private String remark;
}
