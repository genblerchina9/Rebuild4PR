package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 意向金费用明细实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("intention_deposit_fee")
public class IntentionDepositFee implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 费用ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 意向ID
     */
    @TableField("intention_id")
    private Long intentionId;

    /**
     * 费用项目ID
     */
    @TableField("fee_item_id")
    private Long feeItemId;

    /**
     * 费用项目名称
     */
    @TableField("fee_item_name")
    private String feeItemName;

    /**
     * 费用金额
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 已收金额
     */
    @TableField("received_amount")
    private BigDecimal receivedAmount;

    /**
     * 状态（PENDING待收款 PARTIAL部分收款 RECEIVED已收款）
     */
    @TableField("status")
    private String status;

    /**
     * 删除标志：0未删除 1已删除
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /**
     * 创建者
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 排序号
     */
    @TableField("sort_order")
    private Integer sortOrder;
}
