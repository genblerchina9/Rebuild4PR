package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_purchase_contract_fee")
public class SelfPurchaseContractFee implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    @TableField("fee_category")
    private String feeCategory;

    @TableField("fee_name")
    private String feeName;

    @TableField("sign_company_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long signCompanyId;

    @TableField("sign_company_name")
    private String signCompanyName;

    @TableField("charge_method")
    private String chargeMethod;

    @TableField("amount")
    private BigDecimal amount;

    @TableField("start_month")
    private String startMonth;

    @TableField("end_month")
    private String endMonth;

    @TableField("received")
    private Integer received;

    @TableField("payment_method")
    private String paymentMethod;

    @TableField("fee_rate")
    private BigDecimal feeRate;

    @TableField("fee_bearer")
    private String feeBearer;

    @TableField("bearer_ratio")
    private BigDecimal bearerRatio;

    @TableField("remark")
    private String remark;

    @TableField("sort_order")
    private Integer sortOrder;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
