package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SettlementProgressVO {

    private String settlementMonth;
    private Long merchantId;
    private String merchantName;
    private String settlementNo;
    private Long contractId;

    private BigDecimal totalSales;
    private BigDecimal totalCommission;
    private BigDecimal payableAmount;

    private String settlementStatus;
    private String approvalStatus;
    private String billStatus;
    private BigDecimal paidAmount;
    private BigDecimal billAmount;
    private LocalDate dueDate;

    /** 进度状态（Service 层计算） */
    private String progressStatus;
    /** 红黄灯（Service 层计算） */
    private String lightStatus;
}
