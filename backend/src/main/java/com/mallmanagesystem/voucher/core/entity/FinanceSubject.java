package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 财务科目对应表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("finance_subject")
public class FinanceSubject implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** ERP类型(NC/KINGDEE/SAP) */
    @TableField("erp_type")
    private String erpType;

    /** 对照类型(FEE_ITEM/SUPPLIER_CHANNEL/DEPARTMENT) */
    @TableField("mapping_type")
    private String mappingType;

    /** 费用项ID（关联fee_item表，仅FEE_ITEM类型使用） */
    @TableField("fee_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long feeItemId;

    /** 费用项名称 */
    @TableField("fee_item_name")
    private String feeItemName;

    /** 费用项编码 */
    @TableField("fee_item_code")
    private String feeItemCode;

    /** ERP科目代码 */
    @TableField("subject_code")
    private String subjectCode;

    /** ERP科目名称 */
    @TableField("subject_name")
    private String subjectName;

    /** 往来单位ID（可选，为空则通用） */
    @TableField("supplier_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;

    /** 往来单位代码 */
    @TableField("supplier_code")
    private String supplierCode;

    /** 往来单位名称 */
    @TableField("supplier_name")
    private String supplierName;

    /** 门店ID（可选） */
    @TableField("channel_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long channelId;

    /** 门店代码 */
    @TableField("channel_code")
    private String channelCode;

    /** 门店名称 */
    @TableField("channel_name")
    private String channelName;

    /** 签约公司ID（仅SUPPLIER_CHANNEL类型使用） */
    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    /** 签约公司名称 */
    @TableField("sign_company_name")
    private String signCompanyName;

    /** 部门ID（仅DEPARTMENT类型使用） */
    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 部门编码 */
    @TableField("dept_code")
    private String deptCode;

    /** 部门名称 */
    @TableField("dept_name")
    private String deptName;

    /** 删除标记(0:未删除,1:已删除) */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建人 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 备注 */
    @TableField("remark")
    private String remark;
}
