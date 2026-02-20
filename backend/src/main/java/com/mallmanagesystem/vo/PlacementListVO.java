package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 模拟落位列表VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
@Data
public class PlacementListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 铺位ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    /**
     * 铺位名称
     */
    private String shopName;

    /**
     * 楼层名称
     */
    private String floorName;

    /**
     * 面积
     */
    private BigDecimal area;

    /**
     * 规划业态名称
     */
    private String businessTypeName;

    // ========== 落位信息（来自意向表） ==========

    /**
     * 意向ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long intentionId;

    /**
     * 意向状态
     */
    private String intentionStatus;

    /**
     * 品牌ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 品牌等级（INTERNATIONAL/NATIONAL/ORDINARY）
     */
    private String brandLevel;

    /**
     * 品牌类型（ANCHOR/SUB_ANCHOR/STANDARD）
     */
    private String brandType;

    /**
     * 商户ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;

    /**
     * 是否已落位
     */
    private Boolean placed;
}
