package com.mallmanagesystem.service;

/**
 * 邮件服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-19
 */
public interface IEmailService {

    /**
     * 发送发票交付邮件
     *
     * @param toEmail      收件人邮箱
     * @param buyerName    购买方名称（发票抬头）
     * @param invoiceNo    发票号码
     * @param invoiceDate  开票日期
     * @param amount       发票金额
     * @param pdfUrl       PDF下载链接
     * @param ofdUrl       OFD下载链接
     * @param xmlUrl       XML下载链接
     * @return 是否发送成功
     */
    boolean sendInvoiceDeliveryEmail(
            String toEmail,
            String buyerName,
            String invoiceNo,
            String invoiceDate,
            String amount,
            String pdfUrl,
            String ofdUrl,
            String xmlUrl
    );

    /**
     * 发送简单文本邮件
     *
     * @param to      收件人
     * @param subject 主题
     * @param content 内容
     * @return 是否发送成功
     */
    boolean sendSimpleEmail(String to, String subject, String content);

    /**
     * 检查邮件服务是否可用
     *
     * @return 是否可用
     */
    boolean isEmailServiceEnabled();
}
