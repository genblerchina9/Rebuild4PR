package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfInboundVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String inboundNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;
    private String orderNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private String inboundDate;
    private BigDecimal totalAmount;
    private Integer totalQty;
    private String status;
    private String statusLabel;
    private String remark;
    private String orderType;
    private String contractNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long storeId;
    private String storeName;
    private String bizMode;
    private String originalNo;
    private String validDateStart;
    private String validDateEnd;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long buyerId;
    private String buyerName;
    private BigDecimal totalRetailAmount;
    private BigDecimal totalTaxAmount;
    private BigDecimal totalNetAmount;
    private String createBy;
    private String createTime;
    private String approveBy;
    private String approveTime;
    private String inboundType;
    private String inboundTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long reversalOf;
    private String reversalOfNo;
    private Boolean hasReversal;
    private Boolean canReverse;
    private List<SelfInboundItemVO> items;
}
