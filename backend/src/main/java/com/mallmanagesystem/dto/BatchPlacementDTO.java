package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 批量落位DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Data
public class BatchPlacementDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID列表
     */
    @NotNull(message = "落位ID列表不能为空")
    private java.util.List<Long> ids;

    /**
     * 新状态
     */
    @NotNull(message = "状态不能为空")
    private String placementStatus;
}
