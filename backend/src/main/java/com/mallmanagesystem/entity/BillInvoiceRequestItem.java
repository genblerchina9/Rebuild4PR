package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票申请明细实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("bill_invoice_request_item")
public class BillInvoiceRequestItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("request_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestId;

    @TableField("bill_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long billId;

    @TableField("bill_no")
    private String billNo;

    @TableField(value = "amount")
    private BigDecimal amount;
}