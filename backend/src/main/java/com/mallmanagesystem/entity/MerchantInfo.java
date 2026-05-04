package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 商户信息实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_info")
public class MerchantInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 商户编码
     */
    @TableField("merchant_code")
    private String merchantCode;

    /**
     * 商户名称
     */
    @TableField("merchant_name")
    private String merchantName;

    /**
     * 商户等级（INTERNATIONAL/NATIONAL/ORDINARY）
     */
    @TableField("merchant_level")
    private String merchantLevel;

    /**
     * 商户类型（COMPANY公司 INDIVIDUAL个人 FRANCHISE加盟）
     */
    @TableField("merchant_type")
    private String merchantType;

    /**
     * 法定代表人
     */
    @TableField("legal_person")
    private String legalPerson;

    /**
     * 营业执照号
     */
    @TableField("business_license")
    private String businessLicense;

    /**
     * 所属行业ID
     */
    @TableField("industry_id")
    private Long industryId;

    /**
     * 经营品牌ID
     */
    @TableField("brand_id")
    private Long brandId;

    /**
     * 注册资本
     */
    @TableField("registered_capital")
    private BigDecimal registeredCapital;

    /**
     * 成立日期
     */
    @TableField("established_date")
    private LocalDate establishedDate;

    /**
     * 经营范围
     */
    @TableField("business_scope")
    private String businessScope;

    /**
     * 注册地址
     */
    @TableField("registered_address")
    private String registeredAddress;

    /**
     * 办公地址
     */
    @TableField("office_address")
    private String officeAddress;

    /**
     * 联系人
     */
    @TableField("contact_person")
    private String contactPerson;

    /**
     * 联系电话
     */
    @TableField("contact_phone")
    private String contactPhone;

    /**
     * 联系邮箱
     */
    @TableField("contact_email")
    private String contactEmail;

    /**
     * 成立年份
     */
    @TableField("founding_year")
    private Integer foundingYear;

    /**
     * 总部地址
     */
    @TableField("headquarters")
    private String headquarters;

    /**
     * 官方网站
     */
    @TableField("website")
    private String website;

    /**
     * 商户简介
     */
    @TableField("merchant_description")
    private String merchantDescription;

    /**
     * 开户银行
     */
    @TableField("bank_name")
    private String bankName;

    /**
     * 银行账号
     */
    @TableField("bank_account")
    private String bankAccount;

    /**
     * 账户名称
     */
    @TableField("account_name")
    private String accountName;

    /**
     * 税号
     */
    @TableField("tax_number")
    private String taxNumber;

    /**
     * 开票抬头类型: 1=企业 2=个人
     */
    @TableField("invoice_title_type")
    private Integer invoiceTitleType;

    /**
     * 开票抬头名称
     */
    @TableField("invoice_title_name")
    private String invoiceTitleName;

    /**
     * 税号（开票专用）
     */
    @TableField("invoice_tax_no")
    private String invoiceTaxNo;

    /**
     * 开票联系电话
     */
    @TableField("invoice_phone")
    private String invoicePhone;

    /**
     * 开票接收邮箱
     */
    @TableField("invoice_email")
    private String invoiceEmail;

    /**
     * 微信OpenId（用于微信卡包交付）
     */
    @TableField("invoice_open_id")
    private String invoiceOpenId;

    /**
     * 商户状态（POTENTIAL潜在 INTENTION意向 SIGNED签约）
     */
    @TableField("merchant_status")
    private String merchantStatus;

    /**
     * 信用等级
     */
    @TableField("credit_rating")
    private String creditRating;

    /**
     * 合作历史
     */
    @TableField("cooperation_history")
    private String cooperationHistory;

    /**
     * 优选商户（0否1是）
     */
    @TableField("is_preferred")
    private Integer isPreferred;

    /**
     * 备选商户（0否1是）
     */
    @TableField("is_alternative")
    private Integer isAlternative;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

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

    /** 付款账期（天，供应商场景） */
    @TableField("payment_term_days")
    private Integer paymentTermDays;

    /** 信用额度金额（供应商场景） */
    @TableField("credit_limit")
    private java.math.BigDecimal creditLimit;

    /**
     * 关联品牌ID列表（非数据库字段，用于前端交互）
     */
    @TableField(exist = false)
    private java.util.List<Long> brandIds;
}
