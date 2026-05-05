package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R14BatchAgeVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;
    private String batchNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String productName;
    private String inboundDate;
    private Integer remainingQty;
    private BigDecimal unitCost;
    private BigDecimal totalCost;
    private Integer agingDays;
    private String agingBucket;
    private Boolean isWarning;
}
