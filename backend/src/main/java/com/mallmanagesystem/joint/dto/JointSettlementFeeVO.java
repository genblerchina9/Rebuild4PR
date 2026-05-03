package com.mallmanagesystem.joint.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class JointSettlementFeeVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long feeItemId;
    private String feeItemCode;
    private String feeItemName;
    /** 费用属性: COST/FEE */
    private String feeAttribute;
    /** 收款方式: DEDUCT/CASH */
    private String collectionMethod;
    private String feeDescription;
    private BigDecimal amount;
    /** 是否影响应付 */
    private Boolean affectsPayable;
}
