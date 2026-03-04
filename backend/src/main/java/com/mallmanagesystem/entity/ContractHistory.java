package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 合同历史版本实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("contract_history")
public class ContractHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 版本号 */
    @TableField("version")
    private Integer version;

    /** 操作类型: INITIAL/AMENDMENT/RENEWAL */
    @TableField("action_type")
    private String actionType;

    /** 关联记录ID(变更申请ID或续签合同ID) */
    @TableField("action_ref_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long actionRefId;

    /** 完整合同数据JSON快照 */
    @TableField("snapshot_json")
    private String snapshotJson;

    /** 变更摘要 */
    @TableField("change_summary")
    private String changeSummary;

    /** 结构化变更差异JSON */
    @TableField("change_diff")
    private String changeDiff;

    /** 操作人 */
    @TableField("operator")
    private String operator;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
