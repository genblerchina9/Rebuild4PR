package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 手动费用录入DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
public class ManualFeeDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    private Long contractId;

    /**
     * 费用项目ID（关联 base_fee_item）
     */
    @NotNull(message = "费用项目不能为空")
    private Long feeItemId;

    /**
     * 费用类型: NORMAL-正常, ADJUST-调整, REDUCE-减免, SUPPLEMENT-补录
     */
    private String feeType = "NORMAL";

    /**
     * 计入月份 (YYYY-MM)
     */
    @NotNull(message = "计入月份不能为空")
    private String yearMonth;

    /**
     * 出单日期（可选，跟随账单）
     */
    private LocalDate billDate;

    /**
     * 应付截止日（可选，跟随账单）
     */
    private LocalDate dueDate;

    /**
     * 金额（正数=增收，负数=减免）
     */
    @NotNull(message = "金额不能为空")
    private BigDecimal amount;

    /**
     * 备注
     */
    private String remark;

    /**
     * 是否可退还（可选，覆盖费用项默认值）
     */
    private Integer isRefundable;

    /**
     * 是否立即生成账单
     */
    private Boolean generateBill = false;

    /**
     * 合同类型: RENTAL-租赁, JOINT-联营
     */
    private String contractType = "RENTAL";
}
