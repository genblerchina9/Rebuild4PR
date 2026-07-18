package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseContractFeeDTO {
    private Long id;
    private String feeCategory;
    private String feeName;
    private Long signCompanyId;
    private String signCompanyName;
    private String chargeMethod;
    private BigDecimal amount;
    private String startMonth;
    private String endMonth;
    private Integer received;
    private String paymentMethod;
    private BigDecimal feeRate;
    private String feeBearer;
    private BigDecimal bearerRatio;
    private String remark;
    private Integer sortOrder;
}
