package com.mallmanagesystem.vo.report;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 铺位台账VO
 */
@Data
public class ShopLedgerVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String buildingName;
    private String floorName;
    private String shopCode;
    private String shopName;
    private BigDecimal area;
    private BigDecimal rentableArea;
    private String businessTypeName;
    private String status;
    private String progressStatus;

    // 合同关联
    private String merchantName;
    private String brandName;
    private String contractNo;
    private LocalDate contractStart;
    private LocalDate contractEnd;
    private BigDecimal monthlyRent;
}
