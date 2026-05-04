package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfCostAdjustmentVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String adjustmentNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private String sourceType;
    private String sourceTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    private BigDecimal originalCost;
    private BigDecimal actualCost;
    private BigDecimal diffAmount;
    private Integer qty;
    private BigDecimal totalAdjustment;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
}
