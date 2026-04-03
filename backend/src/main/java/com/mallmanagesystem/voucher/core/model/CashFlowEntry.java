package com.mallmanagesystem.voucher.core.model;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 现金流量条目（通用）
 */
@Data
public class CashFlowEntry {
    /** 现金流量项目编码 */
    private String cashFlowCode;
    /** 现金流量项目名称 */
    private String cashFlowName;
    /** 金额 */
    private BigDecimal amount = BigDecimal.ZERO;
    /** 方向（借/贷） */
    private String direction;
}
