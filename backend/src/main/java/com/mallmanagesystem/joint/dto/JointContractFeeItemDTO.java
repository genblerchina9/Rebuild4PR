package com.mallmanagesystem.joint.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 合同费用项目DTO
 */
@Data
public class JointContractFeeItemDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    /** 费用名称 */
    private String feeName;
    /** 收费方式: FIXED_MONTHLY/FIXED_DAILY/FIXED_ONE_TIME/SALES_RATIO */
    private String chargeMethod;
    /** 金额/比例 */
    private BigDecimal amount;
    /** 开始月份(YYYY-MM) */
    private String startMonth;
    /** 结束月份(YYYY-MM) */
    private String endMonth;
    /** 备注 */
    private String remark;
}
