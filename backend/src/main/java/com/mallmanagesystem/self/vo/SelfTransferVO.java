package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfTransferVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String transferNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceWarehouseId;
    private String sourceWarehouseName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long targetWarehouseId;
    private String targetWarehouseName;
    private String transferDate;
    private BigDecimal transferFee;
    private Integer totalQty;
    private BigDecimal totalAmount;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
    private List<SelfTransferItemVO> items;
}
