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
 * 报修单扩展实体
 *
 * @author system
 * @since 2026-03-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wo_repair_detail")
public class RepairDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 工单ID */
    @TableField("order_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    /** 维修类型 */
    @TableField("repair_type")
    private String repairType;

    /** 故障具体位置 */
    @TableField("fault_location")
    private String faultLocation;

    /** 故障详细描述 */
    @TableField("fault_description")
    private String faultDescription;

    /** 维修方式/方案 */
    @TableField("repair_method")
    private String repairMethod;

    /** 材料费用 */
    @TableField("material_cost")
    private BigDecimal materialCost;

    /** 人工费用 */
    @TableField("labor_cost")
    private BigDecimal laborCost;

    /** 总费用 */
    @TableField("total_cost")
    private BigDecimal totalCost;

    /** 维修结果描述 */
    @TableField("repair_result")
    private String repairResult;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;
}
