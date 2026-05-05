package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R22QueryDTO {
    private String startDate;      // yyyy-MM-dd
    private String endDate;        // yyyy-MM-dd
    private Long storeId;
    private Long floorId;
    private String shopType;       // RETAIL/FOOD/ENTERTAINMENT/SERVICE
    private String businessType;   // JOINT/SELF_OPERATED/RENTAL
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
