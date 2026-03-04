package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 装修费用记录实体
 * 运营只产生费用记录，不做收款操作（收款由财务完成）
 *
 * @author system
 * @since 2026-02-27
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("renovation_fee")
public class RenovationFee implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 关联开业筹备ID */
    @TableField("renovation_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long renovationId;

    /** 引用 base_fee_item.id（可为空=自定义费用） */
    @TableField("fee_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long feeItemId;

    /** 费用名称（冗余存储） */
    @TableField("fee_name")
    private String feeName;

    /** 应收金额（元） */
    @TableField("amount")
    private BigDecimal amount;

    /** 是否可退：0否 1是 */
    @TableField("is_refundable")
    private Integer isRefundable;

    /** 备注 */
    @TableField("remark")
    private String remark;

    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    /** 删除标志：0未删除 1已删除 */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建人 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ========== 非数据库字段（LEFT JOIN 回填） ==========

    /** 收款状态（来自 contract_monthly_fee.status） */
    @TableField(exist = false)
    private String paymentStatus;

    /** 已收金额（来自 contract_monthly_fee.paid_amount） */
    @TableField(exist = false)
    private BigDecimal paidAmount;

    /** 关联的月度费用ID（来自 contract_monthly_fee.id） */
    @TableField(exist = false)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long monthlyFeeId;
}
