package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfPurchaseReturnVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    private String storeName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String returnNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    private String contractNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private String returnDate;
    private BigDecimal totalAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal totalNetAmount;
    private Integer totalQty;
    private String returnReason;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
    private List<SelfPurchaseReturnItemVO> items;
}
