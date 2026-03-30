package com.mallmanagesystem.invoice.command;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 开票指令
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class InvoiceIssueCommand {

    /**
     * 业务单号（需唯一）
     */
    private String billNo;

    /**
     * 发票类型: 1=数电普票, 2=数电专票
     */
    private String invoiceType;

    /**
     * 抬头类型: 1=企业, 2=个人, 3=机关事业单位
     */
    private String titleType;

    /**
     * 购方名称
     */
    private String buyerName;

    /**
     * 购方税号
     */
    private String buyerTaxNo;

    /**
     * 购方电话
     */
    private String buyerPhone;

    /**
     * 购方地址
     */
    private String buyerAddress;

    /**
     * 购方银行名称
     */
    private String buyerBankName;

    /**
     * 购方银行账号
     */
    private String buyerBankAccount;

    /**
     * 购方邮箱
     */
    private String buyerEmail;

    /**
     * 交付方式: 1=微信卡包, 2=邮箱, 可逗号分隔
     */
    private String deliverType;

    /**
     * 微信OpenId
     */
    private String buyerOpenId;

    /**
     * 价税合计
     */
    private BigDecimal totalAmount;

    /**
     * 备注
     */
    private String remark;

    /**
     * 开票员
     */
    private String drawer;

    /**
     * 复核人
     */
    private String checker;

    /**
     * 收款人
     */
    private String payee;

    /**
     * 商品明细列表
     */
    private List<InvoiceItem> items;

    /**
     * 平台扩展参数
     */
    private Map<String, Object> extra;

    /**
     * 商品明细
     */
    @Data
    public static class InvoiceItem {
        /**
         * 商品名称
         */
        private String goodsName;

        /**
         * 税收分类编码
         */
        private String taxClassifyCode;

        /**
         * 单位
         */
        private String unit;

        /**
         * 数量
         */
        private BigDecimal quantity;

        /**
         * 不含税单价
         */
        private BigDecimal unitPrice;

        /**
         * 不含税金额
         */
        private BigDecimal amount;

        /**
         * 税率
         */
        private BigDecimal taxRate;

        /**
         * 税额
         */
        private BigDecimal taxAmount;
    }
}