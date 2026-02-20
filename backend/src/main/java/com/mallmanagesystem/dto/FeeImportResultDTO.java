package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 费用导入结果DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
public class FeeImportResultDTO {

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
    private List< FeeImportDTO> errors;

    /**
     * 预览数据（前10条）
     */
    private List<FeeImportDTO> preview;

    /**
     * 确认导入后的结果
     */
    private Integer successCount;

    private Integer failCount;

    private BigDecimal totalAmount;

    private Integer generatedBills;
}
