package com.mallmanagesystem.self.report.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class R21BusinessStructureVO {
    private String businessType;      // JOINT/SELF_OPERATED/RENTAL
    private String businessTypeName;  // 联营/自营/租赁
    private BigDecimal amount;        // 指标金额
    private BigDecimal percentage;    // 占比 (0-100)
    private Integer shopCount;        // 占用铺位数
    private BigDecimal shopArea;      // 占用面积
}
