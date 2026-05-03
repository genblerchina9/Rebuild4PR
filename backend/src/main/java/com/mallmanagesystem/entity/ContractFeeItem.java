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
 * 合同分段费用项实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_fee_item")
public class ContractFeeItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充当前登录组织）
     */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 合同ID
     */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /**
     * 分段ID（NULL表示全局费用）
     */
    @TableField("period_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long periodId;

    /**
     * 费用项目ID（关联base_fee_item）
     */
    @TableField("fee_item_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long feeItemId;

    /**
     * 费用名称（冗余）
     */
    @TableField("fee_item_name")
    private String feeItemName;

    /**
     * 收费主体ID
     */
    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    /**
     * 收费主体名称（冗余）
     */
    @TableField("sign_company_name")
    private String signCompanyName;

    /**
     * 计费方式（FIXED_MONTHLY/FIXED_YEARLY/DAILY/SQM_DAILY/SQM_MONTHLY/SALES_PERCENT/RENT_PERCENT）
     */
    @TableField("calc_type")
    private String calcType;

    /**
     * 计费值
     */
    @TableField("calc_value")
    private BigDecimal calcValue;

    /**
     * 单位
     */
    @TableField("unit")
    private String unit;

    /**
     * 生效开始日期
     */
    @TableField("start_date")
    private LocalDate startDate;

    /**
     * 生效结束日期
     */
    @TableField("end_date")
    private LocalDate endDate;

    /**
     * 是否参与递增
     */
    @TableField("is_increase_enabled")
    private Integer isIncreaseEnabled;

    /**
     * 递增类型（NONE/PERCENT/FIXED）
     */
    @TableField("increase_type")
    private String increaseType;

    /**
     * 递增值
     */
    @TableField("increase_value")
    private BigDecimal increaseValue;

    /**
     * 排序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态（0停用 1正常）
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志（0未删除 1已删除）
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
}
