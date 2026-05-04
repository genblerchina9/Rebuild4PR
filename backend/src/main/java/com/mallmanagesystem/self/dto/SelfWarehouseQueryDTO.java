package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfWarehouseQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private String warehouseType;
    private Long orgId;
    private Long deptId;
    private Integer status;
}
