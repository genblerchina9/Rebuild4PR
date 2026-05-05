package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R20QueryDTO {
    private String startDate;        // yyyy-MM-dd
    private String endDate;          // yyyy-MM-dd
    private String businessType;     // JOINT/SELF_OPERATED/RENTAL (optional filter)
    private Long storeId;            // optional
    private String groupBy = "MONTH"; // DAY/WEEK/MONTH
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
