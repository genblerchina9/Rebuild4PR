package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.util.List;

@Data
public class SelfStocktakingDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private Long warehouseId;
    private String stocktakingDate;
    private String remark;
    private List<SelfStocktakingItemDTO> items;
}
