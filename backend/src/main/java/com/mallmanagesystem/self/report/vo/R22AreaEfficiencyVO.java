package com.mallmanagesystem.self.report.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class R22AreaEfficiencyVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;
    private String shopCode;
    private String shopName;
    private BigDecimal area;            // 铺位面积
    private String businessType;        // 当前经营模式
    private String businessTypeName;    // 经营模式中文名
    private String merchantName;        // 商户名称
    private BigDecimal monthlySales;    // 月销售额
    private BigDecimal monthlyRent;     // 月租金收入
    private BigDecimal salesPerSqm;     // 坪效 = 销售额/面积
    private BigDecimal rentPerSqm;      // 租金坪效 = 租金/面积
    private BigDecimal revenuePerSqm;   // 综合坪效 = (销售额+租金)/面积
}
