package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 创建/编辑退场申请DTO
 */
@Data
public class ContractTerminationDTO {

    /** 合同ID（创建时必填） */
    @NotNull(message = "合同ID不能为空")
    private Long contractId;

    /** 退场类型: NORMAL_EXPIRY / EARLY_TERMINATION */
    @NotNull(message = "退场类型不能为空")
    private String terminationType;

    /** 退场原因 */
    private String exitReason;

    /** 实际退场日期 */
    @NotNull(message = "退场日期不能为空")
    private LocalDate exitDate;

    /** 违约金（仅EARLY_TERMINATION时） */
    private BigDecimal penaltyAmount;

    /** 备注 */
    private String remark;

    /** 结算备注 */
    private String settlementRemark;
}
