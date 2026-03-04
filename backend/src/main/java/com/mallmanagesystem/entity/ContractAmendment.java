package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 合同变更申请实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_amendment")
public class ContractAmendment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 变更编号(BG-原合同号-序号) */
    @TableField("amendment_no")
    private String amendmentNo;

    /** 目标合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 合同编号(冗余) */
    @TableField("contract_no")
    private String contractNo;

    /** 变更类型: RENT/RATE/TERM/FEE/COMPREHENSIVE */
    @TableField("amendment_type")
    private String amendmentType;

    /** 变更原因 */
    @TableField("reason")
    private String reason;

    /** 变更生效日期 */
    @TableField("effective_date")
    private LocalDate effectiveDate;

    /** 变更前合同完整快照(JSON) */
    @TableField("before_snapshot")
    private String beforeSnapshot;

    /** 变更后数据(JSON，仅含变更字段) */
    @TableField("after_data")
    private String afterData;

    /** 变更字段列表(逗号分隔) */
    @TableField("change_fields")
    private String changeFields;

    /** 变更摘要(系统自动生成) */
    @TableField("change_summary")
    private String changeSummary;

    /** 状态: DRAFT/PENDING/APPROVED/REJECTED */
    @TableField("status")
    private String status;

    /** 工作流实例ID */
    @TableField("approval_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    /** 变更应用时间 */
    @TableField("applied_time")
    private LocalDateTime appliedTime;

    /** 应用人 */
    @TableField("applied_by")
    private String appliedBy;

    // ========== 审计字段 ==========

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;
}
