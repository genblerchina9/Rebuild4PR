package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 合同保证金DTO
 */
@Data
public class JointContractDepositDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    /** 保证金类型 */
    private String depositType;
    /** 费用名称 */
    private String feeName;
    /** 金额 */
    private BigDecimal amount;
    /** 是否已收 */
    private Boolean received;
    /** 收费主体ID */
    private Long signCompanyId;
    /** 收费主体名称 */
    private String signCompanyName;
}
