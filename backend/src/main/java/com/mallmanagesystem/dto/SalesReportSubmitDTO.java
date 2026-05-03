package com.mallmanagesystem.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 销售数据提交统一DTO（简化/完整模式共用）
 */
@Data
public class SalesReportSubmitDTO {

    /** 主表ID（更新时传） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 商户ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** 铺位ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    /** 业务类型：RENTAL/JOINT/SELF_OPERATED */
    private String businessType;

    /** 数据来源：MANUAL */
    private String source;

    /** 填报类型：MERCHANT_SELF(商户自报) / OPERATION_PROXY(运营代报) */
    private String reportType;

    /** 终端号 */
    private String terminalNo;

    /** 周期类型：DAILY/MONTHLY */
    private String periodType;

    /** 上报月份 YYYY-MM */
    private String reportMonth;

    /** 上报日期 YYYY-MM-DD */
    private String reportDate;

    /** 交易时间 */
    private LocalDateTime transactionTime;

    /** 备注 */
    private String remark;

    /** 附件JSON */
    private String attachments;

    /** 简化模式：直接传总额 */
    private BigDecimal totalAmount;

    /** 完整模式：商品明细 */
    private List<SalesItemDTO> items;

    /** 完整模式：支付明细 */
    private List<SalesPaymentDTO> payments;
}
