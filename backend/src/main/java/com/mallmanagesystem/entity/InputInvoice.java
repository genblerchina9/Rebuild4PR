package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("input_invoice")
public class InputInvoice {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("invoice_no")
    private String invoiceNo;

    @TableField("invoice_code")
    private String invoiceCode;

    /** 发票类别：ORDINARY-普票/SPECIAL-专票 */
    @TableField("invoice_category")
    private String invoiceCategory;

    /** 开票方ID（商户/供应商 merchant_info.id） */
    @TableField("partner_id")
    private Long partnerId;

    @TableField("seller_name")
    private String sellerName;

    @TableField("seller_tax_no")
    private String sellerTaxNo;

    /** 价税合计（含税额） */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 不含税金额（去税额） */
    @TableField("net_amount")
    private BigDecimal netAmount;

    /** 业务模式：JOINT-联营 */
    @TableField("business_mode")
    private String businessMode;

    @TableField("dept_id")
    private Long deptId;

    @TableField("contract_id")
    private Long contractId;

    /** 关联应付账单ID */
    @TableField("bill_id")
    private Long billId;

    @TableField("invoice_date")
    private LocalDate invoiceDate;

    /** 状态：DRAFT-待核验/VERIFIED-已核验/DISCREPANCY-差异 */
    @TableField("status")
    private String status;

    /** 核验结果：MATCH-匹配/MISMATCH-不匹配 */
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

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;
}