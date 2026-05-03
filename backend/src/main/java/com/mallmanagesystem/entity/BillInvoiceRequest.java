package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 开票申请实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("bill_invoice_request")
public class BillInvoiceRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("request_no")
    private String requestNo;

    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    @TableField("merchant_name")
    private String merchantName;

    @TableField("title_type")
    private Integer titleType;

    @TableField("buyer_name")
    private String buyerName;

    @TableField("buyer_tax_no")
    private String buyerTaxNo;

    @TableField("buyer_phone")
    private String buyerPhone;

    @TableField("buyer_email")
    private String buyerEmail;

    @TableField("deliver_type")
    private String deliverType;

    @TableField("invoice_type")
    private String invoiceType;

    @TableField("buyer_open_id")
    private String buyerOpenId;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("status")
    private String status;

    @TableField("remark")
    private String remark;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 关联发票记录（开票完成后填充，非持久化字段） */
    @TableField(exist = false)
    private BillInvoiceRecord invoiceRecord;

    /** 关联账单明细（非持久化字段） */
    @TableField(exist = false)
    private List<BillInvoiceRequestItem> items;
}