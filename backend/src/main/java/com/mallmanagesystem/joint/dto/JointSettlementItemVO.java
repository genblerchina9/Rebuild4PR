package com.mallmanagesystem.joint.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class JointSettlementItemVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private Long productId;
    private String productCode;
    private String productName;
    private String salesDept;
    private BigDecimal salesQuantity;
    private BigDecimal salesAmount;
    private BigDecimal discountAmount;
    private BigDecimal couponAmount;
    /** 扣率(%) */
    private BigDecimal commissionRate;
    /** 含税结算金额 */
    private BigDecimal taxedSettlement;
    /** 税率 */
    private BigDecimal taxRate;
    /** 税金 */
    private BigDecimal taxAmount;
    /** 去税结算金额 */
    private BigDecimal untaxedSettlement;
}
