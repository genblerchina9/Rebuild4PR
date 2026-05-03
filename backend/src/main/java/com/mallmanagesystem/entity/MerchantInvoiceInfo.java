package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商户开票信息实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_invoice_info")
public class MerchantInvoiceInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 抬头类型：1=企业 2=个人
     */
    @TableField("title_type")
    private Integer titleType;

    /**
     * 开票抬头名称
     */
    @TableField("title_name")
    private String titleName;

    /**
     * 税号（企业必填）
     */
    @TableField("tax_no")
    private String taxNo;

    /**
     * 联系电话
     */
    @TableField("phone")
    private String phone;

    /**
     * 接收邮箱
     */
    @TableField("email")
    private String email;

    /**
     * 微信OpenId（卡包交付用）
     */
    @TableField("open_id")
    private String openId;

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
     * 注册地址
     */
    @TableField("address")
    private String address;

    /**
     * 是否默认：0=否 1=是
     */
    @TableField("is_default")
    private Integer isDefault;

    /**
     * 状态：0=停用 1=启用
     */
    @TableField("status")
    private Integer status;

    /**
     * 备注
     */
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

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;
}
