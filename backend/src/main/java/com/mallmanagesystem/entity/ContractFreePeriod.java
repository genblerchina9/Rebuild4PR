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
 * 合同分段免租段实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_free_period")
public class ContractFreePeriod implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 免租段ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 合同ID
     */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /**
     * 分段ID（属于哪个分段）
     */
    @TableField("period_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long periodId;

    /**
     * 免租段名称（如：装修免租期、首年免租）
     */
    @TableField("period_name")
    private String periodName;

    /**
     * 免租开始日期
     */
    @TableField("start_date")
    private LocalDate startDate;

    /**
     * 免租结束日期
     */
    @TableField("end_date")
    private LocalDate endDate;

    /**
     * 免租天数（自动计算）
     */
    @TableField("free_days")
    private Integer freeDays;

    /**
     * 豁免费用项ID列表，如[1,2,3]
     */
    @TableField("free_fee_items")
    private String freeFeeItems;

    /**
     * 免租金额（自动计算）
     */
    @TableField("free_amount")
    private BigDecimal freeAmount;

    /**
     * 免租原因
     */
    @TableField("free_reason")
    private String freeReason;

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
