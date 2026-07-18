package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfPurchaseOrderVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String orderNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    private String contractNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private String orderType;
    private String bizMode;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private String expectedArrivalDate;
    private String orderValidStart;
    private String orderValidEnd;
    private BigDecimal totalAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal totalNetAmount;
    private BigDecimal totalRetailAmount;
    private Integer totalQty;
    private Integer totalReceivedQty;
    private String status;
    private String statusLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long workflowInstanceId;
    private String remark;
    private String createBy;
    private String createTime;
    private String approveBy;
    private String approveTime;
    private List<SelfPurchaseOrderItemVO> items;
}
