package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 联营合同实体类
 *
 * @author system
 * @since 2026-03-28
 */
@Data
@TableName("joint_contract")
public class JointContract implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同编号（系统生成） */
    @TableField("contract_no")
    private String contractNo;

    /** 手工合同号 */
    @TableField("manual_no")
    private String manualNo;

    /** 商户ID */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** 商户名称（冗余） */
    @TableField("merchant_name")
    private String merchantName;

    /** 资产类型: SHOP/SHARED_SPACE */
    @TableField("asset_type")
    private String assetType;

    /** 经营业态 */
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

    /** 签约组织ID */
    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 经营分类ID（关联 base_business_type Level 2） */
    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    /** 经营分类名称 */
    @TableField("category_name")
    private String categoryName;

    /** 主品牌 */
    @TableField("main_brand")
    private String mainBrand;

    /** 品牌ID列表(JSON数组) */
    @TableField("brand_ids")
    private String brandIds;

    /** 主品牌ID */
    @TableField("main_brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long mainBrandId;

    // ========== 合同期限 ==========

    /** 合同开始日期 */
    @TableField("start_date")
    private LocalDate startDate;

    /** 合同结束日期 */
    @TableField("end_date")
    private LocalDate endDate;

    /** 装修开始日期 */
    @TableField("decoration_start_date")
    private LocalDate decorationStartDate;

    /** 装修结束日期 */
    @TableField("decoration_end_date")
    private LocalDate decorationEndDate;

    /** 开业日期 */
    @TableField("opening_date")
    private LocalDate openingDate;

    // ========== 结算设置 ==========

    /** 结算模式：COMMISSION纯扣率/SALES_GUARANTEE销售保底/GROSS_PROFIT_GUARANTEE毛利保底 */
    @TableField("settlement_mode")
    private String settlementMode;

    /** 每月结算日(1-30, 31=月末) */
    @TableField("settlement_day")
    private Integer settlementDay;

    /** 提前结算日(逗号分隔, 如"10,20") */
    @TableField("advance_settlement_days")
    private String advanceSettlementDays;

    /** 默认扣率（%） */
    @TableField("default_commission_rate")
    private BigDecimal defaultCommissionRate;

    // ========== 签约信息 ==========

    /** 签约部门 */
    @TableField("sign_department")
    private String signDepartment;

    /** 签约人ID */
    @TableField("sign_user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signUserId;

    /** 签约人姓名 */
    @TableField("sign_user_name")
    private String signUserName;

    /** 收费主体ID列表(JSON数组) */
    @TableField("sign_company_ids")
    private String signCompanyIds;

    /** 收费主体名称(逗号分隔) */
    @TableField("sign_company")
    private String signCompany;

    /** 签订日期 */
    @TableField("sign_date")
    private LocalDate signDate;

    // ========== 状态 ==========

    /** 状态：DRAFT草稿/PENDING审批中/EFFECTIVE生效中/EXPIRED已过期/TERMINATED已终止 */
    @TableField("status")
    private String status;

    /** 工作流实例ID */
    @TableField("workflow_instance_id")
    private String workflowInstanceId;

    // ========== 关联合同 ==========

    /** 来源合同ID（续签/变更） */
    @TableField("source_contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceContractId;

    /** 类型：NEW新签/RENEW续签/CHANGE变更 */
    @TableField("contract_type")
    private String contractType;

    /** 备注 */
    @TableField("remark")
    private String remark;

    // ========== 审计字段 ==========

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ========== 状态常量 ==========

    /** 草稿 */
    public static final String STATUS_DRAFT = "DRAFT";
    /** 审批中 */
    public static final String STATUS_PENDING = "PENDING";
    /** 生效中 */
    public static final String STATUS_EFFECTIVE = "EFFECTIVE";
    /** 已过期 */
    public static final String STATUS_EXPIRED = "EXPIRED";
    /** 已终止 */
    public static final String STATUS_TERMINATED = "TERMINATED";

    // ========== 结算模式常量 ==========

    /** 纯扣率 */
    public static final String MODE_COMMISSION = "COMMISSION";
    /** 销售保底 */
    public static final String MODE_SALES_GUARANTEE = "SALES_GUARANTEE";
    /** 毛利保底 */
    public static final String MODE_GROSS_PROFIT_GUARANTEE = "GROSS_PROFIT_GUARANTEE";

    // ========== 合同类型常量 ==========

    /** 新签 */
    public static final String TYPE_NEW = "NEW";
    /** 续签 */
    public static final String TYPE_RENEW = "RENEW";
    /** 变更 */
    public static final String TYPE_CHANGE = "CHANGE";
}
