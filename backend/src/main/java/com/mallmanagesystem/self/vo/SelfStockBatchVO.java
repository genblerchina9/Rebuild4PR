package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfStockBatchVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String skuName;
    private String batchNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inboundItemId;
    private String inboundDate;
    private Integer originalQty;
    private Integer remainingQty;
    private BigDecimal unitCost;
    private Integer isEstimated;
    private String status;
    private String createBy;
    private String createTime;
}
