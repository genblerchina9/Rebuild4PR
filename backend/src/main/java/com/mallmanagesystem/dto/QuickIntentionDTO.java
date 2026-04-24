package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 快速创建意向DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
public class QuickIntentionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资产ID
     */
    @NotNull(message = "资产ID不能为空")
    private Long assetId;

    /**
     * 商户ID
     */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /**
     * 拟议租金
     */
    @NotNull(message = "拟议租金不能为空")
    private BigDecimal proposedRent;

    /**
     * 意向日期（默认当前日期）
     */
    private LocalDate intentionDate;

    /**
     * 拟议面积
     */
    private BigDecimal proposedArea;

    /**
     * 拟议开始日期
     */
    private LocalDate proposedStartDate;

    /**
     * 拟议结束日期
     */
    private LocalDate proposedEndDate;

    /**
     * 免租期（月）
     */
    private Integer rentFreePeriod;

    /**
     * 保证金金额
     */
    private BigDecimal depositAmount;

    /**
     * 付款方式（MONTHLY/QUARTERLY/YEARLY）
     */
    private String paymentMethod;

    /**
     * 备注
     */
    private String remark;

    // ========== 前端表单已有但 DTO 遗漏的字段 ==========

    /**
     * 品牌ID
     */
    private String brandId;

    /**
     * 签约公司
     */
    private String signCompany;

    /**
     * 计租方式（FIXED/COMMISSION/GUARANTEED_HIGHER）
     */
    private String rentCalculation;

    /**
     * 扣点比例
     */
    private BigDecimal commissionRate;

    /**
     * 保底金额
     */
    private BigDecimal guaranteedAmount;

    /**
     * 物业管理费
     */
    private BigDecimal managementFee;

    /**
     * 年递增率
     */
    private BigDecimal annualIncreaseRate;

    /**
     * 经营计划
     */
    private String businessPlan;

    /**
     * 特殊要求
     */
    private String specialRequirements;

    // ========== 意向金字段 ==========

    /**
     * 意向金状态（UNPAID/PAID/REFUNDED）
     */
    private String intentionDepositStatus;

    /**
     * 已缴意向金金额
     */
    private BigDecimal depositPaidAmount;
}
