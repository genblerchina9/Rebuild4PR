package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 模拟落位替换品牌DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-15
 */
@Data
public class PlacementReplaceDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 铺位ID
     */
    @NotNull(message = "铺位ID不能为空")
    private Long shopId;

    /**
     * 新品牌ID
     */
    @NotNull(message = "新品牌ID不能为空")
    private Long newBrandId;

    /**
     * 新业态ID（实际落位业态）
     */
    @NotNull(message = "新业态ID不能为空")
    private Long newBusinessTypeId;

    /**
     * 新商户ID（可选，模拟落位时可能尚未确定商户）
     */
    private Long newMerchantId;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;
}
