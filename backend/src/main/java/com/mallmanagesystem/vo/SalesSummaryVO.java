package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 销售汇总VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalesSummaryVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private BigDecimal totalSales;
    private BigDecimal avgMonthlySales;
    /** 月度趋势 [{month: "2026-01", amount: 12345.00}, ...] */
    private List<Map<String, Object>> monthlyTrend;
    private Integer paymentRecordCount;
}
