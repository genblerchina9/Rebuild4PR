package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营合同保证金实体
 */
@Data
@TableName("joint_contract_deposit")
public class JointContractDeposit implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 保证金类型 */
    @TableField("deposit_type")
    private String depositType;

    /** 费用名称 */
    @TableField("fee_name")
    private String feeName;

    /** 金额 */
    @TableField("amount")
    private BigDecimal amount;

    /** 是否已收: 0-未收, 1-已收 */
    @TableField("received")
    private Integer received;

    /** 收费主体ID */
    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    /** 收费主体名称 */
    @TableField("sign_company_name")
    private String signCompanyName;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
