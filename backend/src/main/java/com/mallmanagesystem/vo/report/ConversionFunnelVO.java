package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 意向转化漏斗VO
 */
@Data
public class ConversionFunnelVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 洽谈记录数 */
    private Integer negotiationCount;

    /** 意向总数 */
    private Integer intentionTotal;

    /** 有效意向数 */
    private Integer activeIntentionCount;

    /** 已转化签约数 */
    private Integer convertedCount;

    /** 合同生效数 */
    private Integer activeContractCount;

    /** 整体转化率 */
    private BigDecimal overallConversionRate;

    /** 意向流失率 */
    private BigDecimal intentionLossRate;

    /** 意向金收取率 */
    private BigDecimal depositRate;

    /** 漏斗阶段列表 */
    private List<FunnelStage> stages;

    /** 各阶段转化率 */
    private List<ConversionRate> conversionRates;

    @Data
    public static class FunnelStage implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 阶段名称 */
        private String stageName;
        /** 阶段Key */
        private String stageKey;
        /** 数量 */
        private Integer count;
        /** 占比 */
        private BigDecimal ratio;
    }

    @Data
    public static class ConversionRate implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 从阶段 */
        private String fromStage;
        /** 到阶段 */
        private String toStage;
        /** 转化率 */
        private BigDecimal rate;
    }
}
