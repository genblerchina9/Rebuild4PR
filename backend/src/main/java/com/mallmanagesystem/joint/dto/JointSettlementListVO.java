package com.mallmanagesystem.joint.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算单列表VO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointSettlementListVO implements Serializable {
    private static final long serialVersionUID = 1L;
    /** 结算单ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    /** 结算单号 */
    private String settlementNo;
    /** 合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;
    /** 合同编号 */
    private String contractNo;
    /** 商户ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;
    /** 商户名称 */
    private String merchantName;
    /** 铺位名称 */
    private String shopNames;
    /** 销售部门 */
    private String salesDeptName;
    /** 结算月份 */
    private String settlementMonth;
    /** 结算开始日期 */
    private LocalDate settlementStartDate;
    /** 结算结束日期 */
    private LocalDate settlementEndDate;
    /** 总销售额 */
    private BigDecimal totalSales;
    /** 应用扣率（%） */
    private BigDecimal appliedRate;
    /** 保底金额 */
    private BigDecimal guaranteeAmount;
    /** 是否达成保底 */
    private Boolean guaranteeMet;
    /** 总分成 */
    private BigDecimal totalCommission;
    /** 支付手续费 */
    private BigDecimal paymentFee;
    /** 调整金额 */
    private BigDecimal adjustmentAmount;
    /** 应付金额 */
    private BigDecimal payableAmount;
    /** 状态 */
    private String status;
    /** 创建时间 */
    private LocalDateTime createTime;
}
