package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 执行清算DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointSettlementSettleDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 调整金额 */
    private BigDecimal adjustmentAmount;

    /** 备注 */
    private String remark;
}
