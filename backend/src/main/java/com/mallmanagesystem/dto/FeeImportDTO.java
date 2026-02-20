package com.mallmanagesystem.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 费用导入行DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-16
 */
@Data
public class FeeImportDTO {

    /**
     * 行号（用于错误提示）
     */
    private Integer rowNum;

    /**
     * 合同编号
     */
    @ExcelProperty("合同编号*")
    private String contractNo;

    /**
     * 商户名称（用于核对）
     */
    @ExcelProperty("商户名称")
    private String merchantName;

    /**
     * 费用项目名称
     */
    @ExcelProperty("费用项目*")
    private String feeItemName;

    /**
     * 费用类型: 正常/调整/减免/补录
     */
    @ExcelProperty("费用类型*")
    private String feeTypeText;

    /**
     * 费用类型代码
     */
    private String feeType;

    /**
     * 计入月份 (YYYY-MM)
     */
    @ExcelProperty("计入月份*")
    private String yearMonth;

    /**
     * 出单日期
     */
    @ExcelProperty("出单日期*")
    private String billDate;

    /**
     * 应付截止日
     */
    @ExcelProperty("应付截止日*")
    private String dueDate;

    /**
     * 金额
     */
    @ExcelProperty("金额*")
    private BigDecimal amount;

    /**
     * 备注
     */
    @ExcelProperty("备注")
    private String remark;

    /**
     * 解析出的合同ID
     */
    private Long contractId;

    /**
     * 解析出的费用项目ID
     */
    private Long feeItemId;

    /**
     * 是否有效
     */
    private Boolean valid;

    /**
     * 错误信息
     */
    private String error;
}
