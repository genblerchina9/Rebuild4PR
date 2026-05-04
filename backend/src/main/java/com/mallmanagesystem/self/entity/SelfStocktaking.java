package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_stocktaking")
public class SelfStocktaking implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    @TableField("stocktaking_no")
    private String stocktakingNo;

    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    @TableField("stocktaking_date")
    private LocalDate stocktakingDate;

    @TableField("total_system_qty")
    private Integer totalSystemQty;

    @TableField("total_actual_qty")
    private Integer totalActualQty;

    @TableField("total_diff_qty")
    private Integer totalDiffQty;

    @TableField("total_diff_amount")
    private BigDecimal totalDiffAmount;

    @TableField("status")
    private String status;

    @TableField("workflow_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long workflowInstanceId;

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
}
