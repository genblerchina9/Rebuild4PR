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
 * 商户预收款实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_prepayment")
public class MerchantPrepayment implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 商户ID（merchant_info.id）
     */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 预收款类型：INTENTION_DEPOSIT/RENOVATION_DEPOSIT/UTILITY_DEPOSIT/OVERPAYMENT/OTHER
     */
    @TableField("prepayment_type")
    private String prepaymentType;

    /**
     * 原始金额
     */
    @TableField("total_amount")
    private BigDecimal totalAmount;

    /**
     * 已冲抵金额
     */
    @TableField("used_amount")
    private BigDecimal usedAmount;

    /**
     * 可用余额
     */
    @TableField("balance")
    private BigDecimal balance;

    /**
     * 来源单号
     */
    @TableField("source_no")
    private String sourceNo;

    /**
     * 收款日期
     */
    @TableField("receive_date")
    private LocalDate receiveDate;

    /**
     * 状态：AVAILABLE/EXHAUSTED/REFUNDED
     */
    @TableField("status")
    private String status;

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

    /**
     * 更新人
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
