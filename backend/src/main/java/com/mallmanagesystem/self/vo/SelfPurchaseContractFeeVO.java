package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseContractFeeVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String feeCategory;
    private String feeName;
    @JsonSerialize(using = ToStringSerializer.class)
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
