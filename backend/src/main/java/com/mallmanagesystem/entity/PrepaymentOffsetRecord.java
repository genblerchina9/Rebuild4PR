package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 预收款冲抵记录实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("prepayment_offset_record")
public class PrepaymentOffsetRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 预收款ID
     */
    @TableField("prepayment_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long prepaymentId;

    /**
     * 账单ID（contract_payment_plan.id）
     */
    @TableField("plan_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long planId;

    /**
     * 账单编号
     */
    @TableField("bill_no")
    private String billNo;

    /**
     * 冲抵金额
     */
    @TableField("offset_amount")
    private BigDecimal offsetAmount;

    /**
     * 冲抵日期
     */
    @TableField("offset_date")
    private LocalDate offsetDate;

    /**
     * 批次号
     */
    @TableField("batch_no")
    private String batchNo;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 是否删除 0否 1是
     */
    @TableLogic
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /**
     * 创建人
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
