package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfPurchaseContractVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String contractNo;
    private String contractType;
    private String contractTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentContractId;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long rootContractId;
    private Integer version;
    private String terminationReason;
    private String manualNo;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private String businessType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;
    private String categoryName;
    private String brandIds;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long mainBrandId;
    private String mainBrand;
    private String purchaseMode;
    private String startDate;
    private String endDate;
    private String paymentTerms;
    private BigDecimal taxRate;
    private BigDecimal totalAmount;
    private String signDate;
    private String specialTerms;
    private String signDepartment;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signUserId;
    private String signUserName;
    private String signCompanyIds;
    private String signCompany;
    private String deptIds;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long saleDeptId;
    private String saleDeptName;
    private String shopIds;
    private String shopNames;
    private BigDecimal totalArea;
    private String status;
    private String statusLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long workflowInstanceId;
    private String attachmentUrl;
    private String remark;
    private String createBy;
    private String createTime;
    private List<SelfPurchaseContractItemVO> items;
    private List<SelfPurchaseContractFeeVO> fees;
}
