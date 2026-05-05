package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R17PSIVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;
    private String skuCode;
    private String productName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String warehouseName;
    private String periodDate;
    private Integer openingQty;
    private BigDecimal openingCost;
    private Integer inboundQty;
    private BigDecimal inboundCost;
    private Integer outboundQty;
    private BigDecimal outboundCost;
    private Integer adjustQty;
    private BigDecimal adjustCost;
    private Integer closingQty;
    private BigDecimal closingCost;
}
