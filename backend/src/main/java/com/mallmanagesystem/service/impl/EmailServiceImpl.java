package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.config.EmailConfig;
import com.mallmanagesystem.service.IEmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

/**
 * 邮件服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-19
 */
@Slf4j
@Service
public class EmailServiceImpl implements IEmailService {

    @Resource
    private JavaMailSender mailSender;

    @Resource
    private EmailConfig emailConfig;

    @Override
    public boolean sendInvoiceDeliveryEmail(
            String toEmail,
            String buyerName,
            String invoiceNo,
            String invoiceDate,
            String amount,
            String pdfUrl,
            String ofdUrl,
            String xmlUrl
    ) {
        if (!isEmailServiceEnabled()) {
            log.warn("邮件服务未启用，无法发送邮件到: {}", toEmail);
            return false;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(emailConfig.getFrom(), emailConfig.getFromName());
            helper.setTo(toEmail);
            helper.setSubject("【" + emailConfig.getFromName() + "】电子发票交付通知");

            // 构建邮件内容（HTML格式）
            String content = buildInvoiceEmailContent(buyerName, invoiceNo, invoiceDate, amount, pdfUrl, ofdUrl, xmlUrl);
            helper.setText(content, true);

            mailSender.send(message);
            log.info("发票交付邮件发送成功: to={}, invoiceNo={}", toEmail, invoiceNo);
            return true;

        } catch (MessagingException e) {
            log.error("发票交付邮件发送失败: to={}, invoiceNo={}, error={}", toEmail, invoiceNo, e.getMessage(), e);
            return false;
        } catch (Exception e) {
            log.error("发票交付邮件发送异常: to={}, invoiceNo={}", toEmail, invoiceNo, e);
            return false;
        }
    }

    @Override
    public boolean sendSimpleEmail(String to, String subject, String content) {
        if (!isEmailServiceEnabled()) {
            log.warn("邮件服务未启用，无法发送邮件到: {}", to);
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(emailConfig.getFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(content);

            mailSender.send(message);
            log.info("简单邮件发送成功: to={}, subject={}", to, subject);
            return true;

        } catch (Exception e) {
            log.error("简单邮件发送失败: to={}, subject={}", to, subject, e);
            return false;
        }
    }

    @Override
    public boolean isEmailServiceEnabled() {
        if (emailConfig == null) {
            log.error("邮件服务检查失败: emailConfig 为 null！");
            return false;
        }

        boolean enabled = emailConfig.isEnabled();
        String host = emailConfig.getHost();
        String username = emailConfig.getUsername();

        boolean hostValid = host != null && !host.isEmpty();
        boolean usernameValid = username != null && !username.isEmpty();

        boolean result = enabled && hostValid && usernameValid;

        if (!result) {
            log.warn("邮件服务未启用: enabled={}, hostValid={}, usernameValid={}",
                    enabled, hostValid, usernameValid);
        }

        return result;
    }

    /**
     * 构建发票交付邮件内容
     */
    private String buildInvoiceEmailContent(
            String buyerName,
            String invoiceNo,
            String invoiceDate,
            String amount,
            String pdfUrl,
            String ofdUrl,
            String xmlUrl
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>");
        sb.append("<html>");
        sb.append("<head>");
        sb.append("<meta charset='UTF-8'>");
        sb.append("<style>");
        sb.append("body { font-family: 'Microsoft YaHei', Arial, sans-serif; line-height: 1.6; color: #333; background: #f5f5f5; margin: 0; padding: 20px; }");
        sb.append(".container { max-width: 600px; margin: 0 auto; background: #fff; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); overflow: hidden; }");
        sb.append(".header { background: linear-gradient(135deg, #2563EB, #3B82F6); color: white; padding: 25px; text-align: center; }");
        sb.append(".header h2 { margin: 0; font-size: 22px; }");
        sb.append(".content { padding: 30px; }");
        sb.append(".info-table { width: 100%; border-collapse: collapse; margin: 20px 0; }");
        sb.append(".info-table td { padding: 12px 15px; border-bottom: 1px solid #e5e7eb; }");
        sb.append(".info-table td:first-child { font-weight: bold; width: 100px; color: #6b7280; background: #f9fafb; }");
        sb.append(".info-table td:last-child { color: #111827; }");
        sb.append(".download-section { margin: 25px 0; padding: 20px; background: #f0f7ff; border-radius: 8px; }");
        sb.append(".download-section h3 { margin: 0 0 15px 0; color: #2563EB; font-size: 16px; }");
        sb.append(".download-item { margin: 12px 0; padding: 10px; background: #fff; border-radius: 6px; border: 1px solid #e5e7eb; }");
        sb.append(".download-item-label { font-weight: bold; color: #374151; margin-bottom: 5px; }");
        sb.append(".download-link { display: inline-block; padding: 8px 16px; margin-top: 5px; background: #2563EB; color: white; text-decoration: none; border-radius: 4px; font-size: 14px; }");
        sb.append(".download-link:hover { background: #1d4ed8; }");
        sb.append(".download-url { font-size: 12px; color: #6b7280; word-break: break-all; margin-top: 8px; }");
        sb.append(".footer { text-align: center; padding: 20px; color: #9ca3af; font-size: 12px; border-top: 1px solid #e5e7eb; background: #f9fafb; }");
        sb.append(".amount { color: #dc2626; font-weight: bold; font-size: 18px; }");
        sb.append("</style>");
        sb.append("</head>");
        sb.append("<body>");
        sb.append("<div class='container'>");

        // 头部
        sb.append("<div class='header'>");
        sb.append("<h2>电子发票交付通知</h2>");
        sb.append("</div>");

        // 内容
        sb.append("<div class='content'>");
        sb.append("<p>尊敬的客户：</p>");
        sb.append("<p>您好！您的电子发票已开具成功，详情如下：</p>");

        // 发票信息
        sb.append("<table class='info-table'>");
        sb.append("<tr><td>发票抬头</td><td>").append(buyerName != null ? buyerName : "-").append("</td></tr>");
        sb.append("<tr><td>发票号码</td><td>").append(invoiceNo != null ? invoiceNo : "-").append("</td></tr>");
        sb.append("<tr><td>开票日期</td><td>").append(invoiceDate != null ? invoiceDate : "-").append("</td></tr>");
        sb.append("<tr><td>价税合计</td><td><span class='amount'>").append(amount != null ? "¥" + amount : "-").append("</span></td></tr>");
        sb.append("</table>");

        // 下载链接
        sb.append("<div class='download-section'>");
        sb.append("<h3>📎 发票文件下载</h3>");

        if (pdfUrl != null && !pdfUrl.isEmpty()) {
            sb.append("<div class='download-item'>");
            sb.append("<div class='download-item-label'>PDF 格式（推荐查看）</div>");
            sb.append("<a href='").append(pdfUrl).append("' class='download-link' target='_blank'>下载 PDF</a>");
            sb.append("<div class='download-url'>").append(pdfUrl).append("</div>");
            sb.append("</div>");
        }
        if (ofdUrl != null && !ofdUrl.isEmpty()) {
            sb.append("<div class='download-item'>");
            sb.append("<div class='download-item-label'>OFD 格式（财务入账）</div>");
            sb.append("<a href='").append(ofdUrl).append("' class='download-link' target='_blank'>下载 OFD</a>");
            sb.append("<div class='download-url'>").append(ofdUrl).append("</div>");
            sb.append("</div>");
        }
        if (xmlUrl != null && !xmlUrl.isEmpty()) {
            sb.append("<div class='download-item'>");
            sb.append("<div class='download-item-label'>XML 格式（数据留存）</div>");
            sb.append("<a href='").append(xmlUrl).append("' class='download-link' target='_blank'>下载 XML</a>");
            sb.append("<div class='download-url'>").append(xmlUrl).append("</div>");
            sb.append("</div>");
        }

        // 如果没有任何链接
        if ((pdfUrl == null || pdfUrl.isEmpty()) && (ofdUrl == null || ofdUrl.isEmpty()) && (xmlUrl == null || xmlUrl.isEmpty())) {
            sb.append("<p style='color: #6b7280;'>暂无下载链接</p>");
        }

        sb.append("</div>");

        sb.append("<p style='color: #6b7280; font-size: 14px;'>如有疑问请联系客服。</p>");
        sb.append("</div>");

        // 页脚
        sb.append("<div class='footer'>");
        sb.append(emailConfig.getFromName());
        sb.append("</div>");

        sb.append("</div>");
        sb.append("</body>");
        sb.append("</html>");

        return sb.toString();
    }
}
