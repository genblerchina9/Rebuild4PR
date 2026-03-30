package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 保底区段DTO（时间段维度）
 */
@Data
public class JointGuaranteePeriodDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 时间段序号 */
    private Integer periodIndex;
    /** 开始日期 */
    private LocalDate startDate;
    /** 结束日期 */
    private LocalDate endDate;
    /** 月保底销售 */
    private BigDecimal monthlyGuaranteeSales;
    /** 保底扣率(%) */
    private BigDecimal guaranteeRate;
    /** 预设月保底毛利 */
    private BigDecimal presetMonthlyGrossProfit;
    /** 实际月保底毛利 */
    private BigDecimal actualMonthlyGrossProfit;
    /** 总保底 */
    private BigDecimal totalGuarantee;
    /** 总毛利 */
    private BigDecimal totalGrossProfit;
    /** 保底档数 */
    private Integer tierCount;
    /** 多档数据 */
    private List<TierItem> tiers;

    /**
     * 多档数据项
     */
    @Data
    public static class TierItem implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 保底销售 */
        private BigDecimal sales;
        /** 保底毛利 */
        private BigDecimal grossProfit;
        /** 扣率 */
        private BigDecimal rate;
    }
}
