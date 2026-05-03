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
 * 结算单详情VO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointSettlementDetailVO implements Serializable {
    private static final long serialVersionUID = 1L;
    // ========== 基本信息 ==========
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
    /** 品牌 */
    private String mainBrand;
    /** 结算月份（YYYY-MM) */
    private String settlementMonth;
    /** 结算开始日期 */
    private LocalDate settlementStartDate;
    /** 结算结束日期 */
    private LocalDate settlementEndDate;
    /** 结算模式 */
    private String settlementMode;
    // ========== 销售明细 ==========
    /** 总销售额 */
    private BigDecimal totalSales;
    /** 现金销售 */
    private BigDecimal cashSales;
    /** 微信销售 */
    private BigDecimal wechatSales;
    /** 支付宝销售 */
    private BigDecimal alipaySales;
    /** 银行卡销售 */
    private BigDecimal bankSales;
    /** 其他销售 */
    private BigDecimal otherSales;
    // ========== 销售明细按支付方式 ==========
    private List<SalesPaymentDetail> salesDetails;
    // ========== 分成计算 ==========
    /** 保底金额 */
    private BigDecimal guaranteeAmount;
    /** 保底扣率 */
    private BigDecimal guaranteeRate;
    /** 是否达成保底 */
    private Boolean guaranteeMet;
    /** 销售差额（未达标时） */
    private BigDecimal salesShortfall;
    /** 应用扣率 */
    private BigDecimal appliedRate;
    /** 基础分成 */
    private BigDecimal baseCommission;
    /** 超额销售 */
    private BigDecimal excessSales;
    /** 超额扣率 */
    private BigDecimal excessRate;
    /** 超额分成 */
    private BigDecimal excessCommission;
    /** 总分成 */
    private BigDecimal totalCommission;
    /** 支付手续费 */
    private BigDecimal paymentFee;
    /** 调整金额 */
    private BigDecimal adjustmentAmount;
    /** 应付金额 */
    private BigDecimal payableAmount;
    // ========== 状态与时间 ==========
    /** 状态 */
    private String status;
    /** 审批状态(PENDING/APPROVING/APPROVED/REJECTED) */
    private String approvalStatus;
    /** 审批流程实例ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 确认时间 */
    private LocalDateTime confirmTime;
    /** 支付时间 */
    private LocalDateTime paymentTime;
    /** 支付操作人 */
    private String paymentBy;
    /** 支付凭证 */
    private String paymentVoucher;
    /** 备注 */
    private String remark;
    // ========== 商品销售明细 ==========
    private List<JointSettlementItemVO> items;
    // ========== 费用明细 ==========
    private List<JointSettlementFeeVO> fees;
    // ========== 开票汇总 ==========
    private JointSettlementInvoiceVO invoiceSummary;
    // ========== 内部类 ==========
    /**
     * 销售支付明细
     */
    @Data
    public static class SalesPaymentDetail implements Serializable {
        /** 支付方式 */
        private String paymentMethod;
        /** 销售金额 */
        private BigDecimal salesAmount;
        /** 占比(%) */
        private BigDecimal salesRatio;
        /** 手续费率(%) */
        private BigDecimal feeRate;
        /** 手续费 */
        private BigDecimal feeAmount;
        /** 净销售额 */
        private BigDecimal netSales;
    }
}
