package com.mallmanagesystem.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 合同变更页面VO
 */
@Data
public class ContractAmendmentPageVO {

    /**
     * 变更记录（如果有）
     */
    private Long amendmentId;
    private String amendmentNo;
    private String amendmentType;
    private String reason;
    private LocalDate effectiveDate;
    private String status;
    private String changeSummary;

    /**
     * 原合同基本信息
     */
    private Long contractId;
    private String contractNo;
    private String contractStatus;

    /**
     * 商户信息
     */
    private Long merchantId;
    private String merchantName;

    /**
     * 铺位信息
     */
    private String assetName;
    private String assetIdStr;
    private Double leaseArea;

    /**
     * 合同期
     */
    private LocalDate contractStart;
    private LocalDate contractEnd;

    /**
     * 签约信息
     */
    private Long signPersonId;
    private String signPerson;
    private String signCompanyIdStr;
    private String signCompany;

    /**
     * 租金条款
     */
    private String rentCalculation;
    private Double standardRent;
    private Double commissionRate;
    private Double guaranteedAmount;
    private Double managementFee;
    private Double promotionFund;
    private Integer rentFreePeriod;
    private Integer operationFreePeriod;
    private Double annualIncreaseRate;
    private Integer increaseCycle;
    private Double depositAmount;
    private Integer depositMonths;
    private String paymentMethod;

    /**
     * 合同条款
     */
    private String specialTerms;
    private String remark;

    /**
     * 原合同分段列表
     */
    private List<Map<String, Object>> periods;

    /**
     * 变更后的数据（如果有）
     */
    private Map<String, Object> afterData;

    /**
     * 锁定的分段ID列表（已确认账单的分段）
     */
    private List<Long> lockedPeriodIds;

    /**
     * 是否有进行中的变更
     */
    private Boolean hasPendingAmendment;
}
