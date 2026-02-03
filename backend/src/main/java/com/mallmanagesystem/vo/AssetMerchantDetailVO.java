package com.mallmanagesystem.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产商户详情VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
public class AssetMerchantDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    // ========== 资产基本信息 ==========

    /**
     * 资产ID
     */
    private Long id;

    /**
     * 资产名称
     */
    private String name;

    /**
     * 面积（平方米）
     */
    private BigDecimal area;

    /**
     * 资产状态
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

    // ========== 招商政策信息 ==========

    /**
     * 政策ID
     */
    private Long policyId;

    /**
     * 政策名称
     */
    private String policyName;

    /**
     * 标准租金
     */
    private BigDecimal standardRent;

    /**
     * 物业管理费
     */
    private BigDecimal managementFee;

    // ========== 意向信息 ==========

    /**
     * 意向ID
     */
    private Long intentionId;

    /**
     * 意向状态
     */
    private String intentionStatus;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;

    // ========== 统计信息 ==========

    /**
     * 洽谈记录数量
     */
    private Integer negotiationCount;
}
