package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfCostingConfigDTO {
    private Long id;
    private Long deptId;
    private String configType;
    private Long targetId;
    private String costingMethod;
    private String effectiveDate;
    private Integer status;
    private String remark;
}
