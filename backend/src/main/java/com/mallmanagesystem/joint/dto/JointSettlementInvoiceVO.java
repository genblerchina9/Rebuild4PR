package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class JointSettlementInvoiceVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 商户应开票金额 = 含税结算金额 + 记成本费用 */
    private BigDecimal merchantInvoiceAmount;
    /** 商场应开票金额 = 记费用合计 */
    private BigDecimal mallInvoiceAmount;
    /** 现金缴纳合计 = 收款方式为CASH的费用合计 */
    private BigDecimal cashPaymentTotal;
}
