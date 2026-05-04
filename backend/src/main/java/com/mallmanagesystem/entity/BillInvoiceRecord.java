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
 * 发票记录实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("bill_invoice_record")
public class BillInvoiceRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("record_no")
    private String recordNo;

    @TableField("request_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestId;

    @TableField("platform")
    private String platform;

    @TableField("platform_bill_no")
    private String platformBillNo;

    @TableField("buyer_name")
    private String buyerName;

    @TableField("buyer_email")
    private String buyerEmail;

    @TableField("platform_request_id")
    private String platformRequestId;

    @TableField("invoice_type")
    private String invoiceType;

    /**
     * 发票方向：OUTPUT 销项（商场→对方）/ INPUT 进项（对方→商场）。老数据默认 OUTPUT。
     */
    @TableField("direction")
    private String direction;

    @TableField("invoice_no")
    private String invoiceNo;

    @TableField("invoice_date")
    private LocalDateTime invoiceDate;

    @TableField("invoice_amount")
    private BigDecimal invoiceAmount;

    /** 税率（0.13 表示 13%）。invoice_amount 视为 gross，ex_tax_amount 视为 net，tax_amount 视为 tax。 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    @TableField("elec_invoice_number")
    private String elecInvoiceNumber;

    @TableField("invoice_code")
    private String invoiceCode;

    @TableField("invoice_serial_no")
    private String invoiceSerialNo;

    @TableField("ex_tax_amount")
    private BigDecimal exTaxAmount;

    @TableField("tax_amount")
    private BigDecimal taxAmount;

    @TableField("pdf_url")
    private String pdfUrl;

    @TableField("ofd_url")
    private String ofdUrl;

    @TableField("xml_url")
    private String xmlUrl;

    @TableField("qr_code")
    private String qrCode;

    @TableField("status")
    private String status;

    @TableField("red_flush_reason")
    private String redFlushReason;

    @TableField("red_flush_time")
    private LocalDateTime redFlushTime;

    @TableField("red_flush_by")
    private String redFlushBy;

    @TableField("original_record_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long originalRecordId;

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
}