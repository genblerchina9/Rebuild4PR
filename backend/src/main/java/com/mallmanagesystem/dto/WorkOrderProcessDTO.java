package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 处理工单DTO
 *
 * @author system
 * @since 2026-03-03
 */
@Data
public class WorkOrderProcessDTO {

    /** 处理备注 */
    private String remark;

    /** 图片URL(JSON数组) */
    private String images;

    // ========== 报修扩展(可选) ==========

    /** 维修方式 */
    private String repairMethod;

    /** 材料费用 */
    private BigDecimal materialCost;

    /** 人工费用 */
    private BigDecimal laborCost;

    /** 维修结果 */
    private String repairResult;
}
