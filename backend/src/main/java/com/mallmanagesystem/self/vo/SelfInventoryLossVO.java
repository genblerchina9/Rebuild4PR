package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfInventoryLossVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String lossNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String specValues;
    private String lossType;
    private String lossTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    private String lossDate;
    private Integer qty;
    private BigDecimal unitCost;
    private BigDecimal amount;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
}
