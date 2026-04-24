package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 铺位档案VO（完整历史时间线）
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetArchiveVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 资产ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;

    /** 铺位编码 */
    private String shopCode;

    /** 铺位名称 */
    private String shopName;

    /** 面积 */
    private BigDecimal area;

    /** 当前状态: OPERATING/VACANT/RENOVATING/RESERVED */
    private String currentStatus;

    /** 当前商户名称 */
    private String currentMerchantName;

    /** 当前品牌名称 */
    private String currentBrandName;

    /** 累计商户数 */
    private Integer totalMerchants;

    /** 累计空置天数 */
    private Integer totalVacantDays;

    /** 平均租期（年） */
    private BigDecimal avgLeaseYears;

    /** 当前合同剩余天数 */
    private Integer remainingDays;

    /** 时间线事件列表 */
    private List<AssetTimelineEventVO> timelineEvents;
}
