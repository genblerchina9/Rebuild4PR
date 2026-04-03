package com.mallmanagesystem.voucher.core.model;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 凭证分录（通用，与ERP无关）
 */
@Data
public class VoucherEntry {
    /** 分录序号 */
    private int detailIndex;
    /** 摘要 */
    private String summary;
    /** 科目编码 */
    private String subjectCode;
    /** 科目名称 */
    private String subjectName;
    /** 借方金额 */
    private BigDecimal debitAmount = BigDecimal.ZERO;
    /** 贷方金额 */
    private BigDecimal creditAmount = BigDecimal.ZERO;
    /** 币种 */
    private String currency = "CNY";
    /** 汇率 */
    private BigDecimal exchangeRate = BigDecimal.ONE;
    /** 辅助核算列表 */
    private List<AuxiliaryEntry> auxiliaries = new ArrayList<AuxiliaryEntry>();
    /** 现金流量列表 */
    private List<CashFlowEntry> cashFlows = new ArrayList<CashFlowEntry>();

    /** 分组字段值（用于分组上传） */
    private String groupFieldValue;
}
