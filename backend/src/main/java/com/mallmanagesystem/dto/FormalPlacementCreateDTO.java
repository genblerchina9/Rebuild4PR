package com.mallmanagesystem.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.DecimalMin;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 正式落位创建DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FormalPlacementCreateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 意向ID
     */
    @NotNull(message = "意向ID不能为空")
    private Long intentionId;

    /**
     * 铺位ID
     */
    @NotNull(message = "铺位ID不能为空")
    private Long shopId;

    /**
     * 计划进场日期
     */
    @NotNull(message = "计划进场日期不能为空")
    private LocalDate startDate;

    /**
     * 工程要求
     */
    private String engineeringRequirements;

    /**
     * 备注
     */
    private String remark;
}
