package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 联营合同费用项目实体
 */
@Data
@TableName("joint_contract_fee_item")
public class JointContractFeeItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 费用名称 */
    @TableField("fee_name")
    private String feeName;

    /** 收费主体ID */
    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    /** 收费主体名称（冗余） */
    @TableField("sign_company_name")
    private String signCompanyName;

    /** 收费方式: FIXED_MONTHLY/FIXED_DAILY/FIXED_ONE_TIME/SALES_RATIO */
    @TableField("charge_method")
    private String chargeMethod;

    /** 金额/比例 */
    @TableField("amount")
    private BigDecimal amount;

    /** 开始月份(YYYY-MM) */
    @TableField("start_month")
    private String startMonth;

    /** 结束月份(YYYY-MM) */
    @TableField("end_month")
    private String endMonth;

    /** 备注 */
    @TableField("remark")
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
