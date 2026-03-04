package com.mallmanagesystem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 意向金费用配置DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntentionDepositFeeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用ID（编辑时传入）
     */
    private Long id;

    /**
     * 意向ID
     */
    @NotNull(message = "意向ID不能为空")
    private Long intentionId;

    /**
     * 费用项目ID
     */
    @NotNull(message = "费用项目ID不能为空")
    private Long feeItemId;

    /**
     * 费用项目名称
     */
    @NotBlank(message = "费用项目名称不能为空")
    private String feeItemName;

    /**
     * 费用金额
     */
    @NotNull(message = "费用金额不能为空")
    @DecimalMin(value = "0.01", message = "费用金额必须大于0")
    private BigDecimal amount;

    /**
     * 费用说明
     */
    private String feeDescription;

    /**
     * 显示顺序
     */
    private Integer sortOrder;

    /**
     * 备注
     */
    private String remark;
}
