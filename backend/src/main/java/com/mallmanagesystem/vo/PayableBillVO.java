package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class PayableBillVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String billNo;
    private String direction;
    private String billSource;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;
    private String partnerName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private BigDecimal grossAmount;
    private BigDecimal netAmount;
    private BigDecimal taxAmount;
    private BigDecimal paidAmount;
    private BigDecimal unpaidAmount;
    private String status;
    private LocalDate billDate;
    private LocalDate dueDate;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long settlementId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    private LocalDateTime createTime;
}