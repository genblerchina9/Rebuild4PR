package com.mallmanagesystem.joint.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 联营扣率设置DTO
 *
 * @author system
 * @since 2026-03-28
 */
@Data
public class JointCommissionRateDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    /** 扣率名称（如：扣率1-主品牌、 扣率2-副品牌) 扣率3-促销品) */
    @NotBlank(message = "扣率名称不能为空")
    private String rateName;
    /** 扣率分组（用于关联同一扣率的不同阶梯) */
    private Integer rateGroup;
    /** 适用阶段（"全部阶段" 或 "第1年 (2024-01-01~2024-12-31)") */
    @NotBlank(message = "适用阶段不能为空")
    private String applicableStage;
    /** 销售金额起 */
    private BigDecimal tierAmountStart;
    /** 销售金额止 */
    private BigDecimal tierAmountEnd;
    /** 阶梯序号（同一rateName内的排序) */
    private Integer tierIndex;
    /** 扣率（%） */
    @NotNull(message = "扣率不能为空")
    @DecimalMin(value = "0", message = "扣率不能小于0")
    @DecimalMax(value = "100", message = "扣率不能大于100")
    private BigDecimal commissionRate;
}
