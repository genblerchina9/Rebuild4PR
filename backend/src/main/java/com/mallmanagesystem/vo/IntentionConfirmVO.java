package com.mallmanagesystem.vo;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 意向确认单VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IntentionConfirmVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 意向ID
     */
    private Long id;

    /**
     * 意向书编号
     */
    private String intentionNo;

    /**
     * 意向确认单编号
     */
    private String confirmationNo;

    /**
     * 确认状态
     */
    private String confirmationStatus;

    /**
     * 确认状态名称
     */
    private String confirmationStatusName;

    /**
     * 确认日期
     */
    private LocalDate confirmationDate;

    /**
     * 确认人
     */
    private String confirmedBy;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 品牌logo
     */
    private String brandLogo;

    /**
     * 品牌联系人
     */
    private String brandContact;

    /**
     * 品牌联系电话
     */
    private String brandPhone;

    /**
     * 品牌联系邮箱
     */
    private String brandEmail;

    /**
     * 资产ID
     */
    private Long assetId;

    /**
     * 资产名称
     */
    private String assetName;

    /**
     * 资产类型
     */
    private String assetType;

    /**
     * 业态ID
     */
    private Long businessTypeId;

    /**
     * 业态名称
     */
    private String businessTypeName;

    /**
     * 意向日期
     */
    private LocalDate intentionDate;

    /**
     * 意向等级
     */
    private String priorityLevel;

    /**
     * 意向等级名称
     */
    private String priorityLevelName;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;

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
     * 意向金总金额
     */
    private BigDecimal totalDepositAmount;

    /**
     * 已缴意向金
     */
    private BigDecimal depositPaidAmount;

    /**
     * 意向金应缴日期
     */
    private LocalDate depositDueDate;

    /**
     * 意向金状态
     */
    private String intentionDepositStatus;

    /**
     * 意向金状态名称
     */
    private String intentionDepositStatusName;

    /**
     * 锁定天数
     */
    private Integer lockDays;

    /**
     * 锁定到期日期
     */
    private LocalDate lockExpireDate;

    /**
     * 经营计划
     */
    private String businessPlan;

    /**
     * 特殊要求
     */
    private String specialRequirements;

    /**
     * 费用明细列表
     */
    private List<IntentionDepositFeeVO> feeList;

    /**
     * 收款记录列表
     */
    private List<IntentionDepositRecordVO> recordList;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建者
     */
    private String createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 意向金费用明细VO
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class IntentionDepositFeeVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private Long intentionId;
        private Long feeItemId;
        private String feeName;
        private BigDecimal feeAmount;
        private String feeDescription;
        private Integer sortOrder;
        private String remark;
    }

    /**
     * 意向金收款记录VO
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class IntentionDepositRecordVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private Long intentionId;
        private String receiptNo;
        private BigDecimal receiptAmount;
        private LocalDate receiptDate;
        private String paymentMethod;
        private String paymentAccount;
        private String payerName;
        private String voucherUrl;
        private String receiptStatus;
        private String receiptStatusName;
        private Long confirmedBy;
        private String confirmedByName;
        private LocalDateTime confirmedTime;
        private BigDecimal deductedAmount;
        private BigDecimal refundAmount;
        private String remark;
    }
}
