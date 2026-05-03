package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同详情VO（JOIN查询商户名、铺位名、品牌名）
 *
 * @author system
 * @since 2026-02-09
 */
@Data
public class ContractDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String contractNo;
    private String manualContractNo;

    // 续签/变更
    private String contractType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentContractId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long rootContractId;
    private Integer version;
    private String parentContractNo;

    // 甲方
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String signPerson;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signPersonId;
    private LocalDate signDate;

    // 乙方
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    private String merchantName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;
    private String brandName;
    private String brandIdStr;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long mainBrandId;
    private String signCompany;
    private String signCompanyIdStr;

    // 商铺
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;
    private String assetIdStr;
    private String assetName;
    private String assetType;
    private BigDecimal leaseArea;

    // 期限
    private LocalDate contractStart;
    private LocalDate contractEnd;
    private LocalDate renovationStart;
    private LocalDate renovationEnd;
    private LocalDate openingDate;

    // 收款方式
    private String paymentCollectionType;

    // 分解方式
    private String splitType;

    // 业态
    private String businessType;
    private String businessTypeName;

    // 销售部门
    @JsonSerialize(using = ToStringSerializer.class)
    private Long salesDeptId;
    private String salesDeptName;

    // 经营分类
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;
    private String categoryName;

    // 销售采集方式
    private String salesCollectionMethod;

    // 租金条款
    private String rentCalculation;
    private BigDecimal standardRent;
    private BigDecimal commissionRate;
    private BigDecimal guaranteedAmount;
    private BigDecimal managementFee;
    private BigDecimal promotionFund;

    // 免租与递增
    private Integer rentFreePeriod;
    private Integer operationFreePeriod;
    private BigDecimal annualIncreaseRate;
    private Integer increaseCycle;

    // 保证金与付款
    private BigDecimal depositAmount;
    private Integer depositMonths;
    private String paymentMethod;

    // 状态
    private String contractStatus;
    private String approvalStatus;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    // 特殊约定
    private String specialTerms;
    private String remark;

    // 关联
    @JsonSerialize(using = ToStringSerializer.class)
    private Long intentionId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long policyId;
    private String policyName;

    // 审计
    private Integer status;
    private String createBy;
    private LocalDateTime createTime;
    private String updateBy;
    private LocalDateTime updateTime;
}
