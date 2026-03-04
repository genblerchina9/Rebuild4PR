package com.mallmanagesystem.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 销售上报导入行DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-27
 */
@Data
public class SalesImportDTO {

    /**
     * 行号（用于错误提示）
     */
    private Integer rowNum;

    /**
     * 商户编号
     */
    @ExcelProperty("商户编号*")
    private String merchantCode;

    /**
     * 商户名称（用于核对）
     */
    @ExcelProperty("商户名称")
    private String merchantName;

    /**
     * 铺位编号
     */
    @ExcelProperty("铺位编号*")
    private String shopCode;

    /**
     * 周期类型
     */
    @ExcelProperty("周期类型*")
    private String periodType;

    /**
     * 上报日期（YYYY-MM-DD 或 YYYY-MM）
     */
    @ExcelProperty("上报日期*")
    private String reportDate;

    /**
     * 销售金额
     */
    @ExcelProperty("销售金额*")
    private BigDecimal salesAmount;

    /**
     * 备注
     */
    @ExcelProperty("备注")
    private String remark;

    /**
     * 解析出的商户ID
     */
    private Long merchantId;

    /**
     * 解析出的铺位ID
     */
    private Long shopId;

    /**
     * 解析出的合同ID
     */
    private Long contractId;

    /**
     * 是否有效
     */
    private Boolean valid;

    /**
     * 错误信息
     */
    private String error;

    /**
     * 附件列表
     */
    private String attachments;
}
