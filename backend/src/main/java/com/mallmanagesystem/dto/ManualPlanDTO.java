package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * 手动生成账单DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
public class ManualPlanDTO {

    /**
     * 合同ID
     */
    @NotNull(message = "合同ID不能为空")
    private Long contractId;

    /**
     * 月度费用ID列表（与periodNum/yearMonth二选一）
     */
    private List<Long> monthlyFeeIds;

    /**
     * 指定期数（与monthlyFeeIds二选一）
     */
    private Integer periodNum;

    /**
     * 指定月份（与monthlyFeeIds二选一）
     */
    private String yearMonth;
}
