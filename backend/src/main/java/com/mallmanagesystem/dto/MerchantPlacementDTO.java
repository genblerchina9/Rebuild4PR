package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 品牌落位DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Data
public class MerchantPlacementDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID（编辑时需要）
     */
    private Long id;

    /**
     * 铺位ID
     */
    @NotNull(message = "铺位ID不能为空")
    private Long shopId;

    /**
     * 品牌ID
     */
    @NotNull(message = "品牌ID不能为空")
    private Long brandId;

    /**
     * 业态ID
     */
    @NotNull(message = "业态ID不能为空")
    private Long businessTypeId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 落位类型
     */
    private String placementType;

    /**
     * 优先级（1=首选, 2=次选, 3=备选）
     */
    private Integer priority;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;

    /**
     * 落位面积
     */
    private BigDecimal placementArea;

    /**
     * 计划开始日期
     */
    private LocalDate startDate;

    /**
     * 计划结束日期
     */
    private LocalDate endDate;

    /**
     * 可视化X坐标
     */
    private BigDecimal positionX;

    /**
     * 可视化Y坐标
     */
    private BigDecimal positionY;

    /**
     * 可视化配置
     */
    private String visualConfig;

    /**
     * 备注
     */
    private String remark;
}
