package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 合同续签/变更对比VO
 */
@Data
public class ContractCompareVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 原合同信息 */
    private ContractSummary original;

    /** 新合同/变更后信息 */
    private ContractSummary current;

    /** 费用变化（含财务影响） */
    private List<FeeChangeItem> feeChanges;

    /** 重要合同条款变化 */
    private List<TermChangeItem> termChanges;

    /** 其他信息变化 */
    private List<OtherChangeItem> otherChanges;

    @Data
    public static class ContractSummary implements Serializable {
        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;
        private String contractNo;
        private String contractType;
        private Integer version;
        private String merchantName;
        private String assetName;

        // 核心对比字段
        private LocalDate contractStart;
        private LocalDate contractEnd;
        private BigDecimal standardRent;
        private BigDecimal commissionRate;
        private BigDecimal guaranteedAmount;
        private BigDecimal managementFee;
        private BigDecimal promotionFund;
        private BigDecimal annualIncreaseRate;
        private String paymentMethod;
        private String specialTerms;
    }

    @Data
    public static class FeeChangeItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 字段标识: standardRent, managementFee... */
        private String field;
        /** 显示名称 */
        private String label;
        /** 原值 */
        private BigDecimal oldValue;
        /** 新值 */
        private BigDecimal newValue;
        /** 原合同期总额 */
        private BigDecimal oldTotal;
        /** 新合同期总额 */
        private BigDecimal newTotal;
        /** 总额差异 = newTotal - oldTotal */
        private BigDecimal impact;
    }

    @Data
    public static class TermChangeItem implements Serializable {
        private static final long serialVersionUID = 1L;

        private String field;
        private String label;
        private String oldValue;
        private String newValue;
        /** 枚举显示名（如 "固定租金"） */
        private String oldLabel;
        /** 枚举显示名（如 "扣率租金"） */
        private String newLabel;
    }

    @Data
    public static class OtherChangeItem implements Serializable {
        private static final long serialVersionUID = 1L;

        private String field;
        private String label;
        private String oldValue;
        private String newValue;
    }
}
