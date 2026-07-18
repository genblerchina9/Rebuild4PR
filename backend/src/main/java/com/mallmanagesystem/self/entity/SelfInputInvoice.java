package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("self_input_invoice")
public class SelfInputInvoice implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    @TableField("invoice_no")
    private String invoiceNo;

    @TableField("invoice_code")
    private String invoiceCode;

    @TableField("invoice_category")
    private String invoiceCategory;

    @TableField("supplier_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;

    @TableField("supplier_name")
    private String supplierName;

    @TableField("seller_tax_no")
    private String sellerTaxNo;

    @TableField("gross_amount")
    private BigDecimal grossAmount;

    @TableField("tax_rate")
    private BigDecimal taxRate;

    @TableField("tax_amount")
    private BigDecimal taxAmount;

    @TableField("net_amount")
    private BigDecimal netAmount;

    @TableField("purchase_order_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long purchaseOrderId;

    @TableField("bill_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long billId;

    @TableField("invoice_date")
    private LocalDate invoiceDate;

    @TableField("status")
    private String status;

    @TableField("verify_result")
    private String verifyResult;

    @TableField("verify_comment")
    private String verifyComment;

    @TableField("verified_by")
    private String verifiedBy;

    @TableField("verified_time")
    private LocalDateTime verifiedTime;

    @TableField("image_url")
    private String imageUrl;

    @TableField("remark")
    private String remark;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
