package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfPayableVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String billSource;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;
    private String partnerName;
    private String yearMonth;
    private String billDate;
    private String dueDate;
    private String feeItemName;
    private BigDecimal originalAmount;
    private BigDecimal grossAmount;
    private BigDecimal taxAmount;
    private BigDecimal netAmount;
    private BigDecimal paidAmount;
    private BigDecimal unpaidAmount;
    private String status;
    private String statusLabel;
    private String remark;
    private String createBy;
    private String createTime;
}
