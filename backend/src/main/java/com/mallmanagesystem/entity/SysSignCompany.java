package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 签约公司实体类
 * 管理集团/门店下的多个法人主体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_sign_company")
public class SysSignCompany {

    @TableId(value = "id", type = IdType.AUTO)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 所属组织ID（集团或门店） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 公司名称 */
    private String companyName;

    /** 公司编码（统一社会信用代码） */
    private String companyCode;

    /** 法定代表人 */
    private String legalPerson;

    /** 联系电话 */
    private String contactPhone;

    /** 注册地址 */
    private String address;

    /** 开户银行 */
    private String bankName;

    /** 银行账号 */
    private String bankAccount;

    /** 经营范围 */
    private String businessScope;

    /** 排序 */
    private Integer sortOrder;

    /** 状态：1启用 0停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 删除标志 */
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

    /** 所属组织名称（非数据库字段） */
    @TableField(exist = false)
    private String orgName;
}
