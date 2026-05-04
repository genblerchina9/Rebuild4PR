package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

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
    @JsonSerialize(using = ToStringSerializer.class)
    private Long supplierId;
    private String supplierName;
    private String purchaseMode;
    private String startDate;
    private String endDate;
    private String paymentTerms;
    private BigDecimal taxRate;
    private BigDecimal totalAmount;
    private String status;
    private String statusLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long workflowInstanceId;
    private String attachmentUrl;
    private String remark;
    private String createBy;
    private String createTime;
}
