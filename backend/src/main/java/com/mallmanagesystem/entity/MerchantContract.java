package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 招商合同实体类
 *
 * @author system
 * @since 2026-02-09
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_contract")
public class MerchantContract implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同编号(自动生成) */
    @TableField("contract_no")
    private String contractNo;

    /** 手工合同号 */
    @TableField("manual_contract_no")
    private String manualContractNo;

    /** 合同类型: NEW-新签, RENEWAL-续签 */
    @TableField("contract_type")
    private String contractType;

    /** 原合同ID(续签时指向被续签的合同) */
    @TableField("parent_contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentContractId;

    /** 根合同ID(合同链路首节点) */
    @TableField("root_contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long rootContractId;

    /** 合同版本号(每次变更+1) */
    @TableField("version")
    private Integer version;

    // ========== 甲方信息 ==========

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    @TableField("sign_person")
    private String signPerson;

    @TableField("sign_person_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signPersonId;

    @TableField("sign_date")
    private LocalDate signDate;

    // ========== 乙方信息 ==========

    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    @TableField("brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    @TableField("brand_ids")
    private String brandIdStr;

    @TableField("main_brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long mainBrandId;

    @TableField("sign_company")
    private String signCompany;

    @TableField("sign_company_ids")
    private String signCompanyIdStr;

    // ========== 商铺信息 ==========

    @TableField("asset_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;

    @TableField("asset_ids")
    private String assetIdStr;

    /** 资产类型: SHOP/OFFICE_SPACE/ADVERTISING/WAREHOUSE/PARKING/SHARED_SPACE */
    @TableField("asset_type")
    private String assetType;

    @TableField("lease_area")
    private BigDecimal leaseArea;

    // ========== 合同期限 ==========

    @TableField("contract_start")
    private LocalDate contractStart;

    @TableField("contract_end")
    private LocalDate contractEnd;

    @TableField("renovation_start")
    private LocalDate renovationStart;

    @TableField("renovation_end")
    private LocalDate renovationEnd;

    @TableField("opening_date")
    private LocalDate openingDate;

    // ========== 收款方式 ==========

    @TableField("payment_collection_type")
    private String paymentCollectionType;

    /** 分解方式：NATURAL_YEAR(自然年) / CONTRACT_YEAR(合同年) */
    @TableField("split_type")
    private String splitType;

    /** 业态：RETAIL/FOOD/ENTERTAINMENT/SERVICE/MIXED */
    @TableField("business_type")
    private String businessType;

    /** 业态名称 */
    @TableField("business_type_name")
    private String businessTypeName;

    /** 销售部门ID */
    @TableField("sales_dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long salesDeptId;

    /** 销售部门名称 */
    @TableField("sales_dept_name")
    private String salesDeptName;

    /** 经营分类ID（关联 base_business_type Level 2） */
    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    /** 经营分类名称 */
    @TableField("category_name")
    private String categoryName;

    /** 销售采集方式：POS/MERCHANT_REPORT/AUTO_COLLECT/OTHER */
    @TableField("sales_collection_method")
    private String salesCollectionMethod;

    // ========== 租金条款 ==========

    @TableField("rent_calculation")
    private String rentCalculation;

    @TableField("standard_rent")
    private BigDecimal standardRent;

    @TableField("commission_rate")
    private BigDecimal commissionRate;

    @TableField("guaranteed_amount")
    private BigDecimal guaranteedAmount;

    @TableField("management_fee")
    private BigDecimal managementFee;

    @TableField("promotion_fund")
    private BigDecimal promotionFund;

    // ========== 免租与递增 ==========

    @TableField("rent_free_period")
    private Integer rentFreePeriod;

    @TableField("operation_free_period")
    private Integer operationFreePeriod;

    @TableField("annual_increase_rate")
    private BigDecimal annualIncreaseRate;

    @TableField("increase_cycle")
    private Integer increaseCycle;

    // ========== 保证金与付款 ==========

    @TableField("deposit_amount")
    private BigDecimal depositAmount;

    @TableField("deposit_months")
    private Integer depositMonths;

    @TableField("payment_method")
    private String paymentMethod;

    // ========== 合同状态 ==========

    @TableField("contract_status")
    private String contractStatus;

    /** 审批状态：PENDING/APPROVED/REJECTED，NULL=未提交审批 */
    @TableField("approval_status")
    private String approvalStatus;

    /** 关联的审批流程实例ID */
    @TableField("approval_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    // ========== 特殊约定 ==========

    @TableField("special_terms")
    private String specialTerms;

    /** 合同附件JSON */
    @TableField("attachments")
    private String attachments;

    @TableField("remark")
    private String remark;

    // ========== 关联 ==========

    @TableField("intention_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long intentionId;

    @TableField("policy_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long policyId;

    // ========== 审计字段 ==========

    @TableField("status")
    private Integer status;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ========== 非数据库字段 ==========

    @TableField(exist = false)
    private String merchantName;

    @TableField(exist = false)
    private String brandName;

    @TableField(exist = false)
    private String assetName;

    @TableField(exist = false)
    private String orgName;

    @TableField(exist = false)
    private String deptName;
}
