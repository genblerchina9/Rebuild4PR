package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商户申请抵扣DTO
 */
@Data
public class DepositOffsetDTO {

    /** 保证金ID */
    private Long depositId;

    /** 抵扣金额 */
    private BigDecimal amount;

    /** 要抵扣的账单列表 */
    private List<BillOffsetItem> bills;

    /** 申请说明 */
    private String reason;

    @Data
    public static class BillOffsetItem {
        /** 账单ID */
        private Long billId;
        /** 抵扣金额 */
        private BigDecimal offsetAmount;
    }
}
