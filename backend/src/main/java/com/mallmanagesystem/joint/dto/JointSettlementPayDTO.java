package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 标记已支付DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointSettlementPayDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 支付凭证 */
    private String paymentVoucher;
}
