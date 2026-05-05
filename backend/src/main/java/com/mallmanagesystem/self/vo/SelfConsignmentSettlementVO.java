package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfConsignmentSettlementVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String settlementNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private String settlementMonth;
    private BigDecimal totalSales;
    private BigDecimal totalQuantity;
    private BigDecimal agreementPrice;
    private BigDecimal payableAmount;
    private BigDecimal adjustmentAmount;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
}
