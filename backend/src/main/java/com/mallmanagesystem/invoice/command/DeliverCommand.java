package com.mallmanagesystem.invoice.command;

import lombok.Data;

/**
 * 补交付指令
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class DeliverCommand {

    /**
     * 发票号码
     */
    private String invoiceNo;

    /**
     * 交付方式: 1=微信卡包, 2=邮箱
     */
    private String deliverType;

    /**
     * 购方邮箱（deliverType=2时必填）
     */
    private String buyerEmail;

    /**
     * 微信OpenId（deliverType=1时必填）
     */
    private String buyerOpenId;

    /**
     * 购方手机号（deliverType=3时必填，短信交付）
     */
    private String buyerPhone;
}