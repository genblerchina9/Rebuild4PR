package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 保证金新增DTO
 */
@Data
public class DepositCreateDTO {

    /** 商户ID */
    private Long merchantId;

    /** 合同ID */
    private Long contractId;

    /** 类型（兼容旧数据，新数据使用 feeItemId） */
    private String depositType;

    /** 关联费用项目ID */
    private Long feeItemId;

    /** 来源 */
    private String sourceType;

    /** 来源单据ID */
    private Long sourceId;

    /** 来源单号 */
    private String sourceNo;

    /** 保证金总额 */
    private BigDecimal totalAmount;

    /** 是否意向金 */
    private Integer isIntention;

    /** 意向ID */
    private Long intentionId;

    /** 备注 */
    private String remark;
}
