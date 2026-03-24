package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 欠费校验结果VO
 */
@Data
public class ArrearsCheckVO {

    /** 是否有欠费 */
    private Boolean hasArrears;

    /** 欠费总金额 */
    private BigDecimal totalArrears;

    /** 欠费账单列表 */
    private List<ArrearsBill> bills;

    @Data
    public static class ArrearsBill {
        private Long billId;
        private String billNo;
        private String periodName;
        private BigDecimal amount;
        private BigDecimal paidAmount;
        private BigDecimal arrearsAmount;
    }
}
