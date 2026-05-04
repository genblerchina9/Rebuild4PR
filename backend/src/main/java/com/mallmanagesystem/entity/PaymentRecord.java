package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 收款记录实体
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-23
 */
@Data
@TableName("payment_record")
public class PaymentRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 商户ID */
    private Long merchantId;

    /** 商户名称（冗余） */
    private String merchantName;

    /** 收款日期 */
    private LocalDate paymentDate;

    /** 付款方式：BANK/WECHAT/ALIPAY/CASH/CHECK */
    private String paymentMethod;

    /** 银行回单号 */
    private String bankReceiptNo;

    /** 本次收款总金额 */
    private BigDecimal totalAmount;

    /** 税率（0.13 表示 13%） */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 含税金额 */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 去税金额 */
    @TableField("net_amount")
    private BigDecimal netAmount;

    /** 预收款冲抵金额 */
    private BigDecimal totalOffsetAmount;

    /** 滞纳金合计 */
    private BigDecimal totalLateFee;

    /** 备注 */
    private String remark;

    /** 状态：PENDING-待审核, CONFIRMED-已确认, REJECTED-已驳回 */
    private String status;

    /** 收付方向：IN 收款 / OUT 付款。老数据默认 IN。 */
    @TableField("direction")
    private String direction;

    /** 收付种类：CASH/BANK/CHECK/OFFSET/OTHER */
    @TableField("payment_kind")
    private String paymentKind;

    /** 业务管理部门ID（双线管理-业务线） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 提交人 */
    private String submitBy;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 审核人 */
    private String confirmBy;

    /** 审核时间 */
    private LocalDateTime confirmTime;

    /** 驳回原因 */
    private String rejectReason;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.UPDATE)
    private String updateBy;

    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
