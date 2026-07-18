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
@TableName("self_inbound")
public class SelfInbound implements Serializable {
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

    @TableField("inbound_no")
    private String inboundNo;

    @TableField("order_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    @TableField("order_no")
    private String orderNo;

    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    @TableField("supplier_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;

    @TableField("supplier_name")
    private String supplierName;

    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    @TableField("inbound_date")
    private LocalDate inboundDate;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("total_qty")
    private Integer totalQty;

    @TableField("status")
    private String status;

    @TableField("remark")
    private String remark;

    @TableField("order_type")
    private String orderType;

    @TableField("contract_no")
    private String contractNo;

    @TableField("store_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;

    @TableField("store_name")
    private String storeName;

    @TableField("biz_mode")
    private String bizMode;

    @TableField("original_no")
    private String originalNo;

    @TableField("valid_date_start")
    private LocalDate validDateStart;

    @TableField("valid_date_end")
    private LocalDate validDateEnd;

    @TableField("buyer_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long buyerId;

    @TableField("buyer_name")
    private String buyerName;

    @TableField("total_retail_amount")
    private BigDecimal totalRetailAmount;

    @TableField("total_tax_amount")
    private BigDecimal totalTaxAmount;

    @TableField("total_net_amount")
    private BigDecimal totalNetAmount;

    @TableField("dept_name")
    private String deptName;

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

    @TableField("inbound_type")
    private String inboundType;

    @TableField("reversal_of")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long reversalOf;
}
