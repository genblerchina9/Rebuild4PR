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
 * 合同分段阶梯扣率实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_period_commission")
public class ContractPeriodCommission implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 合同分段ID
     */
    @TableField("period_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long periodId;

    /**
     * 扣率档位序号
     */
    @TableField("tier_index")
    private Integer tierIndex;

    /**
     * 销售额起始值
     */
    @TableField("sales_start")
    private BigDecimal salesStart;

    /**
     * 销售额结束值（NULL表示无限）
     */
    @TableField("sales_end")
    private BigDecimal salesEnd;

    /**
     * 扣率%
     */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    /**
     * 排序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
