package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同退场申请实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_termination")
public class ContractTermination implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 退场编号 TC-YYYYMMDD-NNN */
    @TableField("termination_no")
    private String terminationNo;

    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    @TableField("contract_no")
    private String contractNo;

    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    @TableField("merchant_name")
    private String merchantName;

    @TableField("asset_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;

    @TableField("asset_name")
    private String assetName;

    // ========== 退场信息 ==========

    /** 退场类型: NORMAL_EXPIRY / EARLY_TERMINATION */
    @TableField("termination_type")
    private String terminationType;

    /** 退场原因: CONTRACT_EXPIRED / BREACH / NEGOTIATED / OTHER */
    @TableField("exit_reason")
    private String exitReason;

    /** 实际退场日期 */
    @TableField("exit_date")
    private LocalDate exitDate;

    /** 合同到期日(冗余) */
    @TableField("contract_end_date")
    private LocalDate contractEndDate;

    @TableField("remark")
    private String remark;

    // ========== 费用结算 ==========

    /** 应收未收 */
    @TableField("total_outstanding")
    private BigDecimal totalOutstanding;

    /** 应退金额(押金等) */
    @TableField("total_refundable")
    private BigDecimal totalRefundable;

    /** 违约金(手动填写) */
    @TableField("penalty_amount")
    private BigDecimal penaltyAmount;

    /** 净结算(正=商户欠款,负=商场退款) */
    @TableField("net_settlement")
    private BigDecimal netSettlement;

    @TableField("settlement_remark")
    private String settlementRemark;

    // ========== 流程状态 ==========

    /** 退场状态: DRAFT/PENDING/COMPLETED/CANCELLED */
    @TableField("status")
    private String status;

    /** 审批状态: PENDING/APPROVED/REJECTED */
    @TableField("approval_status")
    private String approvalStatus;

    @TableField("approval_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    // ========== 商户交还确认（辅助凭证） ==========

    /** 商户交还确认 0=未确认 1=已确认 */
    @TableField("handover_confirmed")
    private Integer handoverConfirmed;

    /** 交还确认时间 */
    @TableField("handover_time")
    private LocalDateTime handoverTime;

    /** 交还确认照片JSON数组 */
    @TableField("handover_images")
    private String handoverImages;

    /** 交还备注 */
    @TableField("handover_remark")
    private String handoverRemark;

    // ========== 审计字段 ==========

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
