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
@TableName("self_purchase_order")
public class SelfPurchaseOrder implements Serializable {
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

    @TableField("order_no")
    private String orderNo;

    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    @TableField("contract_no")
    private String contractNo;

    @TableField("supplier_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;

    @TableField("supplier_name")
    private String supplierName;

    @TableField("order_type")
    private String orderType;

    @TableField("biz_mode")
    private String bizMode;

    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    @TableField("expected_arrival_date")
    private LocalDate expectedArrivalDate;

    @TableField("order_valid_start")
    private LocalDate orderValidStart;

    @TableField("order_valid_end")
    private LocalDate orderValidEnd;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("total_tax_amount")
    private BigDecimal totalTaxAmount;

    @TableField("total_net_amount")
    private BigDecimal totalNetAmount;

    @TableField("total_retail_amount")
    private BigDecimal totalRetailAmount;

    @TableField("total_qty")
    private Integer totalQty;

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

    @TableField("approve_by")
    private String approveBy;

    @TableField("approve_time")
    private LocalDateTime approveTime;
}
