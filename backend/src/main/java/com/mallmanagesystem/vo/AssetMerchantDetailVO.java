package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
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
     * 资产编码
     */
    private String code;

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
    @JsonSerialize(using = ToStringSerializer.class)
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
    @JsonSerialize(using = ToStringSerializer.class)
    private Long intentionId;

    /**
     * 意向状态
     */
    private String intentionStatus;

    /**
     * 商户ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;

    /**
     * 意向编号
     */
    private String intentionNo;

    /**
     * 意向金状态（UNPAID/PAID/REFUNDED）
     */
    private String intentionDepositStatus;

    /**
     * 已缴意向金金额
     */
    private BigDecimal depositPaidAmount;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 品牌名称
     */
    private String brandName;

    // ========== 合同信息 ==========

    /**
     * 合同ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /**
     * 合同编号
     */
    private String contractNo;

    /**
     * 合同状态
     */
    private String contractStatus;

    /**
     * 合同开始日期
     */
    private String contractStart;

    /**
     * 合同结束日期
     */
    private String contractEnd;

    // ========== 统计信息 ==========

    /**
     * 洽谈记录数量
     */
    private Integer negotiationCount;
}
