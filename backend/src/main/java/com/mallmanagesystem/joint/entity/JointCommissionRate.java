package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营扣率设置实体（用户自定义扣率名称）
 *
 * @author system
 * @since 2026-03-28
 */
@Data
@TableName("joint_commission_rate")
public class JointCommissionRate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 扣率名称（如：扣率1-主品牌、扣率2-副品牌、扣率3-促销品） */
    @TableField("rate_name")
    private String rateName;

    /** 扣率分组（用于关联同一扣率的不同阶梯） */
    @TableField("rate_group")
    private Integer rateGroup;

    /** 适用阶段（全部阶段 / 第1年 (2024-01-01~2024-12-31) / ...） */
    @TableField("applicable_stage")
    private String applicableStage;

    /** 销售金额起 */
    @TableField("tier_amount_start")
    private BigDecimal tierAmountStart;

    /** 销售金额止 */
    @TableField("tier_amount_end")
    private BigDecimal tierAmountEnd;

    /** 阶梯序号（同一rateName内的排序） */
    @TableField("tier_index")
    private Integer tierIndex;

    /** 扣率（%） */
    @TableField("commission_rate")
    private BigDecimal commissionRate;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

}
