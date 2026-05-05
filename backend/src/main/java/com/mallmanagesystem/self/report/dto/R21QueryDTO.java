package com.mallmanagesystem.self.report.dto;

import lombok.Data;

@Data
public class R21QueryDTO {
    private String startDate;     // yyyy-MM-dd
    private String endDate;       // yyyy-MM-dd
    private Long storeId;         // optional
    private String metric = "SALES"; // SALES/REVENUE/PROFIT
}
