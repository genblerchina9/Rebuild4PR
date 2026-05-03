package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 销售支付明细（对齐 pos_app.order_payments，动态行存储）
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_sales_payment")
public class MerchantSalesPayment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 关联 merchant_sales_report.id */
    @TableField("report_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long reportId;

    /** 支付方式编码 → sys_pay_instrument.instrument_code */
    @TableField("payment_method_code")
    private String paymentMethodCode;

    /** 支付方式名称（冗余快照） */
    @TableField("payment_method_name")
    private String paymentMethodName;

    /** 金额 */
    @TableField("amount")
    private BigDecimal amount;

    @TableField("create_time")
    private LocalDateTime createTime;
}
