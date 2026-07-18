package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfPurchaseContractDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String contractNo;
    private String contractType;
    private Long parentContractId;
    private Long rootContractId;
    private Integer version;
    private String terminationReason;
    private String manualNo;
    private Long supplierId;
    private String supplierName;
    private String businessType;
    private Long categoryId;
    private String categoryName;
    private String brandIds;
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
    private Long signUserId;
    private String signUserName;
    private String signCompanyIds;
    private String signCompany;
    private String deptIds;
    private Long saleDeptId;
    private String saleDeptName;
    private String shopIds;
    private String shopNames;
    private BigDecimal totalArea;
    private String attachmentUrl;
    private String remark;
    private List<SelfPurchaseContractItemDTO> items;
    private List<SelfPurchaseContractFeeDTO> fees;
}
