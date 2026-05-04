package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfPurchaseContractQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private Long supplierId;
    private String purchaseMode;
    private String status;
    private String startDate;
    private String endDate;
}
