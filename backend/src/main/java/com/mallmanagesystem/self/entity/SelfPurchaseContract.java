package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_purchase_contract")
public class SelfPurchaseContract implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    @TableField("contract_no")
    private String contractNo;

    @TableField("contract_type")
    private String contractType;

    @TableField("parent_contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentContractId;

    @TableField("root_contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long rootContractId;

    @TableField("version")
    private Integer version;

    @TableField("termination_reason")
    private String terminationReason;

    @TableField("supplier_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;

    @TableField("supplier_name")
    private String supplierName;

    @TableField("business_type")
    private String businessType;

    @TableField("category_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    @TableField("category_name")
    private String categoryName;

    @TableField("brand_ids")
    private String brandIds;

    @TableField("main_brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long mainBrandId;

    @TableField("main_brand")
    private String mainBrand;

    @TableField("purchase_mode")
    private String purchaseMode;

    @TableField("start_date")
    private LocalDate startDate;

    @TableField("end_date")
    private LocalDate endDate;

    @TableField("payment_terms")
    private String paymentTerms;

    @TableField("tax_rate")
    private BigDecimal taxRate;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("status")
    private String status;

    @TableField("workflow_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long workflowInstanceId;

    @TableField("attachment_url")
    private String attachmentUrl;

    @TableField("remark")
    private String remark;

    @TableField("manual_no")
    private String manualNo;

    @TableField("sign_date")
    private LocalDate signDate;

    @TableField("special_terms")
    private String specialTerms;

    @TableField("sign_department")
    private String signDepartment;

    @TableField("sign_user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signUserId;

    @TableField("sign_user_name")
    private String signUserName;

    @TableField("sign_company_ids")
    private String signCompanyIds;

    @TableField("sign_company")
    private String signCompany;

    @TableField("dept_ids")
    private String deptIds;

    @TableField("sale_dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long saleDeptId;

    @TableField("sale_dept_name")
    private String saleDeptName;

    @TableField("shop_ids")
    private String shopIds;

    @TableField("shop_names")
    private String shopNames;

    @TableField("total_area")
    private BigDecimal totalArea;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
