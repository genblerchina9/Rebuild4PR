package com.mallmanagesystem.self.report.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class R20SalesComparisonVO {
    private String period;           // time period label (e.g. "2026-05")
    private String businessType;     // JOINT/SELF_OPERATED/RENTAL/TOTAL
    private String businessTypeName; // 联营/自营/租赁/合计
    private BigDecimal salesAmount;  // 含税销售额
    private BigDecimal netAmount;    // 去税销售额
    private BigDecimal costAmount;   // 成本（自营）
    private BigDecimal grossProfit;  // 毛利
    private Integer transactionCount; // 交易笔数
}
