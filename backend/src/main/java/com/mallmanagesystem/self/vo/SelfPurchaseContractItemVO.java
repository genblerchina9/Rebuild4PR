package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPurchaseContractItemVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long productId;
    private String productCode;
    private String skuCode;
    private String skuBarcode;
    private String productName;
    private String specification;
    private String unit;
    private BigDecimal retailPrice;
    private BigDecimal taxInclusivePrice;
    private BigDecimal taxExclusivePrice;
    private BigDecimal wholesalePrice;
    private BigDecimal taxRate;
    private BigDecimal amount;
    private String remark;
    private Integer sortOrder;

    // 非DB字段：关联合同信息
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    private String contractNo;
    private String contractStatus;
}
