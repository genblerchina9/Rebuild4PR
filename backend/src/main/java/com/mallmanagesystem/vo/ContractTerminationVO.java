package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 退场申请详情VO
 */
@Data
public class ContractTerminationVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String terminationNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    private String contractNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    private String merchantName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;
    private String assetName;

    // 退场信息
    private String terminationType;
    private String exitReason;
    private LocalDate exitDate;
    private LocalDate contractEndDate;
    private String remark;

    // 费用结算
    private BigDecimal totalOutstanding;
    private BigDecimal totalRefundable;
    private BigDecimal penaltyAmount;
    private BigDecimal netSettlement;
    private String settlementRemark;

    // 流程状态
    private String status;
    private String approvalStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    // 审计
    private String createBy;
    private LocalDateTime createTime;
    private String updateBy;
    private LocalDateTime updateTime;

    // JOIN 字段
    private String orgName;
    private String deptName;
    private String brandName;
    private LocalDate contractStart;
    private BigDecimal depositAmount;
}
