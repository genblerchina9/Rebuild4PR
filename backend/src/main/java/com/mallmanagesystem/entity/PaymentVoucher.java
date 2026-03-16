package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 付款凭证实体
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Data
@TableName("payment_voucher")
public class PaymentVoucher {

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 账单ID（关联contract_payment_plan.id）
     */
    private Long planId;

    /**
     * 账单编号
     */
    private String billNo;

    /**
     * 凭证类型：IMAGE-图片, PDF-PDF文件
     */
    private String voucherType;

    /**
     * 凭证文件URL
     */
    private String fileUrl;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 付款金额
     */
    private BigDecimal paidAmount;

    /**
     * 付款日期
     */
    private LocalDate paidDate;

    /**
     * 付款方式：WECHAT-微信, ALIPAY-支付宝, BANK-银行转账, CASH-现金
     */
    private String paymentMethod;

    /**
     * 支付通道：MANUAL-手动, WECHAT-微信支付, ALIPAY-支付宝, UNION-银联（预留扩展）
     */
    private String paymentChannel;

    /**
     * 第三方交易流水号（预留扩展）
     */
    private String transactionNo;

    /**
     * 备注说明
     */
    private String remark;

    /**
     * 提交人用户名
     */
    private String submitBy;

    /**
     * 提交时间
     */
    private LocalDateTime submitTime;

    /**
     * 状态：PENDING-待处理, PROCESSED-已处理, REJECTED-已驳回
     */
    private String status;

    /**
     * 处理人用户名
     */
    private String processBy;

    /**
     * 处理时间
     */
    private LocalDateTime processTime;

    /**
     * 处理意见
     */
    private String processRemark;

    /**
     * 删除标记：0-未删除, 1-已删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 创建人
     */
    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    @TableField(fill = FieldFill.UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
