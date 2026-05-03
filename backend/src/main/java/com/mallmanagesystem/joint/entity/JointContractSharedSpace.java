package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营合同共享空间关联实体
 */
@Data
@TableName("joint_contract_shared_space")
public class JointContractSharedSpace implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 共享空间ID */
    @TableField("shared_space_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sharedSpaceId;

    /** 空间编码（冗余） */
    @TableField("space_code")
    private String spaceCode;

    /** 空间名称（冗余） */
    @TableField("space_name")
    private String spaceName;

    /** 面积（冗余） */
    @TableField("area")
    private BigDecimal area;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
