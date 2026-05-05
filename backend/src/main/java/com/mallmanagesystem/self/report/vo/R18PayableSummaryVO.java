package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R18PayableSummaryVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private BigDecimal totalPayable;
    private BigDecimal totalPaid;
    private BigDecimal totalUnpaid;
    private BigDecimal overdueAmount;
    private String aging0to30;
    private String aging31to60;
    private String aging61to90;
    private String agingOver90;
}
