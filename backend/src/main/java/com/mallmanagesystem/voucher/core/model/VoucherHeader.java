package com.mallmanagesystem.voucher.core.model;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 凭证头信息（通用，与ERP无关）
 */
@Data
public class VoucherHeader {
    /** 凭证日期（yyyy-MM-dd） */
    private String voucherDate;
    /** 会计期间 */
    private String accountingPeriod;
    /** 制单人 */
    private String maker;
    /** 凭证类别（记/付/收/转） */
    private String voucherKind;
    /** 附件张数 */
    private Integer attachmentNum;
    /** 公司编码 */
    private String companyCode;
    /** 公司名称 */
    private String companyName;
    /** 账簿编码 */
    private String bookCode;
    /** 备用字段：OU编码 */
    private String ouCode;
    /** 备用字段：OU名称 */
    private String ouName;
    /** 摘要 */
    private String memo;
}
