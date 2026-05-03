package com.mallmanagesystem.joint.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 联营合同详情VO（包含完整信息， *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointContractDetailVO implements Serializable {
    private static final long serialVersionUID = 1L;
    // ========== 基本信息 ==========
    /** 合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    /** 合同编号 */
    private String contractNo;
    /** 手工合同号 */
    private String manualNo;
    /** 合同类型： NEW/RENEW/CHANGE */
    private String contractType;
    /** 来源合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceContractId;
    // ========== 商户信息 ==========
    /** 商户ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    /** 商户名称 */
    private String merchantName;
    /** 资产类型: SHOP/SHARED_SPACE */
    private String assetType;
    /** 经营业态 */
    private String businessType;
    /** 业态名称 */
    private String businessTypeName;
    /** 销售部门ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long salesDeptId;
    /** 销售部门名称 */
    private String salesDeptName;
    /** 经营分类ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;
    /** 经营分类名称 */
    private String categoryName;
    /** 契约类型 */
    private String contractCategory;
    /** 主品牌 */
    private String mainBrand;
    /** 主品牌ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long mainBrandId;
    /** 品牌ID列表 */
    private List<Long> brandIds;
    /** 所有品牌名称 */
    private List<String> allBrands;
    // ========== 顺位信息 ==========
    /** 铺位ID列表 */
    private List<Long> shopIds;
    /** 铺位名称列表 */
    private List<String> shopNames;
    /** 共享空间ID列表 */
    private List<Long> sharedSpaceIds;
    /** 共享空间名称列表 */
    private List<String> sharedSpaceNames;
    /** 总面积 */
    private BigDecimal totalArea;
    // ========== 合同期限 ==========
    /** 开始日期 */
    private LocalDate startDate;
    /** 结束日期 */
    private LocalDate endDate;
    /** 装修开始日期 */
    private LocalDate decorationStartDate;
    /** 装修结束日期 */
    private LocalDate decorationEndDate;
    /** 开业日期 */
    private LocalDate openingDate;
    // ========== 结算设置 ==========
    /** 结算模式： COMMISSION/SALES_GUARANTEE/GROSS_PROFIT_GUARANTEE */
    private String settlementMode;
    /** 每月结算日 */
    private Integer settlementDay;
    /** 提前结算日(逗号分隔) */
    private String advanceSettlementDays;
    /** 提前结算日列表(前端多选用) */
    private List<Integer> advanceSettlementDayList;
    /** 默认扣率（%） */
    private BigDecimal defaultCommissionRate;
    // ========== 签约信息 ==========
    /** 签约部门 */
    private String signDepartment;
    /** 签约人ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signUserId;
    /** 签约人姓名 */
    private String signUserName;
    /** 收费主体ID列表 */
    private List<Long> signCompanyIds;
    /** 收费主体名称(逗号分隔) */
    private String signCompany;
    /** 签订日期 */
    private LocalDate signDate;
    // ========== 状态 ==========
    /** 状态 */
    private String status;
    /** 工作流实例ID */
    private String workflowInstanceId;
    // ========== 备注 ==========
    private String remark;
    // ========== 关联数据 ==========
    /** 保底区段列表 */
    private List<JointGuaranteePeriodDTO> guaranteePeriods;
    /** 扣率设置列表 */
    private List<JointCommissionRateDTO> commissionRates;
    /** 费用项目列表 */
    private List<JointPaymentFeeDTO> paymentFees;
    /** 保证金列表 */
    private List<JointContractDepositDTO> deposits;
    /** 费用项目明细列表 */
    private List<JointContractFeeItemDTO> feeItems;
}
