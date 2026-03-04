package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 销售上报导入结果DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-27
 */
@Data
public class SalesImportResultDTO {

    /**
     * 导入ID（临时）
     */
    private String importId;

    /**
     * 总行数
     */
    private Integer totalRows;

    /**
     * 有效行数
     */
    private Integer validRows;

    /**
     * 无效行数
     */
    private Integer invalidRows;

    /**
     * 错误列表
     */
    private List<SalesImportDTO> errors;

    /**
     * 预览数据（前10条）
     */
    private List<SalesImportDTO> preview;

    /**
     * 确认导入后的结果
     */
    private Integer successCount;

    private Integer failCount;

    /**
     * 总销售金额
     */
    private BigDecimal totalSalesAmount;
}
