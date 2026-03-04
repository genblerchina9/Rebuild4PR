package com.mallmanagesystem.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 图层资产VO（核心VO，包含图层颜色）
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
public class AssetLayerVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资产ID
     */
    private Long id;

    /**
     * 资产名称
     */
    private String name;

    /**
     * 资产编码
     */
    private String code;

    /**
     * 面积（平方米）
     */
    private BigDecimal area;

    /**
     * 位置数据（Canvas坐标JSON字符串）
     */
    private String positionData;

    /**
     * 图层颜色（关键字段，根据图层类型动态计算）
     * 例如: #67C23A（绿色-已签约）
     */
    private String layerColor;

    /**
     * 悬浮提示内容
     * 例如: "A101 | 50㎡ | 已出租"
     */
    private String tooltip;

    // ========== 资产基本信息 ==========

    /**
     * 资产类型（SHOP/PARKING/SHARED_SPACE/WAREHOUSE/ADVERTISING）
     */
    private String assetType;

    /**
     * 资产状态（AVAILABLE/RENTED/RESERVED/MAINTENANCE）
     */
    private String status;

    /**
     * 业态类型ID
     */
    private Long businessTypeId;

    /**
     * 业态类型名称
     */
    private String businessTypeName;

    // ========== 招商信息 ==========

    /**
     * 意向ID
     */
    private Long intentionId;

    /**
     * 意向状态（ACTIVE/CONVERTED/EXPIRED/CANCELLED）
     */
    private String intentionStatus;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 洽谈记录数量
     */
    private Integer negotiationCount;

    /**
     * 招商进度状态（ENTERED/RENOVATING/SIGNED/ACTIVE/NEGOTIATING/RESERVED/MAINTENANCE/VACANT）
     */
    private String progressStatus;
}
