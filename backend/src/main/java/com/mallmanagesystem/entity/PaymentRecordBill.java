package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 收款记录-账单关联实体
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Data
@TableName("payment_record_bill")
public class PaymentRecordBill {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 收款记录ID */
    private Long paymentRecordId;

    /** 账单ID */
    private Long planId;

    /** 账单编号（冗余） */
    private String billNo;

    /** 本次收款金额 */
    private BigDecimal paidAmount;

    /** 滞纳金 */
    private BigDecimal lateFeeAmount;

    /** 预收款冲抵金额 */
    private BigDecimal offsetAmount;

    /** 账单更新时间（乐观锁） */
    private LocalDateTime planUpdateTime;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
