package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 可视化坐标更新DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Data
public class PlacementPositionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID
     */
    @NotNull(message = "落位ID不能为空")
    private Long id;

    /**
     * X坐标
     */
    private BigDecimal positionX;

    /**
     * Y坐标
     */
    private BigDecimal positionY;

    /**
     * 可视化配置
     */
    private String visualConfig;
}
