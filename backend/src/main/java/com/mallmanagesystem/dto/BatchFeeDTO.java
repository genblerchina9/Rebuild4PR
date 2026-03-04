package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 批量费用录入DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
public class BatchFeeDTO {

    /**
     * 合同ID列表
     */
    @NotEmpty(message = "合同列表不能为空")
    private List<Long> contractIds;

    /**
     * 费用项目ID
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
     * 出单日期
     */
    @NotNull(message = "出单日期不能为空")
    private LocalDate billDate;

    /**
     * 应付截止日
     */
    @NotNull(message = "应付截止日不能为空")
    private LocalDate dueDate;

    /**
     * 金额模式: FIXED-固定金额, RATIO-按比例, AREA-按面积
     */
    private String amountMode = "FIXED";

    /**
     * 金额/比例（负数表示减免）
     */
    @NotNull(message = "金额/比例不能为空")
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
}
