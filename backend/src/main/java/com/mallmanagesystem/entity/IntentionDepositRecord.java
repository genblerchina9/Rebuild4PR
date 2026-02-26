package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 意向金收款记录实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("intention_deposit_record")
public class IntentionDepositRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 记录ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 收款单号
     */
    @TableField("record_no")
    private String recordNo;

    /**
     * 意向ID
     */
    @TableField("intention_id")
    private Long intentionId;

    /**
     * 意向金费用ID
     */
    @TableField("deposit_fee_id")
    private Long depositFeeId;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 铺位ID
     */
    @TableField("shop_id")
    private Long shopId;

    /**
     * 品牌ID
     */
    @TableField("brand_id")
    private Long brandId;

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
     * 收款金额
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 收款方式
     */
    @TableField("payment_method")
    private String paymentMethod;

    /**
     * 收款时间
     */
    @TableField("payment_time")
    private LocalDateTime paymentTime;

    /**
     * 凭证号
     */
    @TableField("voucher_no")
    private String voucherNo;

    /**
     * 凭证文件
     */
    @TableField("voucher_file")
    private String voucherFile;

    /**
     * 收款人ID
     */
    @TableField("receiver_id")
    private Long receiverId;

    /**
     * 收款人名称
     */
    @TableField("receiver_name")
    private String receiverName;

    /**
     * 抵扣状态（NONE未抵扣 PARTIAL部分抵扣 FULL全额抵扣）
     */
    @TableField("deduct_status")
    private String deductStatus;

    /**
     * 抵扣金额
     */
    @TableField("deduct_amount")
    private BigDecimal deductAmount;

    /**
     * 抵扣合同ID
     */
    @TableField("deduct_contract_id")
    private Long deductContractId;

    /**
     * 抵扣时间
     */
    @TableField("deduct_time")
    private LocalDateTime deductTime;

    /**
     * 退款状态（NONE未退款 APPLIED申请中 APPROVED已批准 REFUNDED已退款）
     */
    @TableField("refund_status")
    private String refundStatus;

    /**
     * 退款金额
     */
    @TableField("refund_amount")
    private BigDecimal refundAmount;

    /**
     * 退款原因
     */
    @TableField("refund_reason")
    private String refundReason;

    /**
     * 退款申请时间
     */
    @TableField("refund_apply_time")
    private LocalDateTime refundApplyTime;

    /**
     * 退款申请人
     */
    @TableField("refund_apply_by")
    private String refundApplyBy;

    /**
     * 退款批准时间
     */
    @TableField("refund_approve_time")
    private LocalDateTime refundApproveTime;

    /**
     * 退款批准人
     */
    @TableField("refund_approve_by")
    private String refundApproveBy;

    /**
     * 退款时间
     */
    @TableField("refund_time")
    private LocalDateTime refundTime;

    /**
     * 退款凭证
     */
    @TableField("refund_voucher")
    private String refundVoucher;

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
}
