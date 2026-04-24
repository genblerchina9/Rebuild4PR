package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 铺位档案时间线事件VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetTimelineEventVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 事件类型: CONTRACT/VACANCY/RENOVATION/EXIT/INTENTION */
    private String eventType;

    /** 开始日期 */
    private LocalDate startDate;

    /** 结束日期 */
    private LocalDate endDate;

    /** 商户名称 */
    private String merchantName;

    /** 品牌名称 */
    private String brandName;

    /** 合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 合同编号 */
    private String contractNo;

    /** 月均销售额 */
    private BigDecimal monthlySalesAvg;

    /** 退场原因 */
    private String exitReason;

    /** 租金金额 */
    private BigDecimal rentAmount;

    /** 状态: ACTIVE/COMPLETED/UPCOMING */
    private String status;
}
