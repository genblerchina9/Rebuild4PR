package com.mallmanagesystem.config;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * 邮件配置类
 * <p>
 * 支持 QQ 邮箱、企业邮箱等 SMTP 服务
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-19
 */
@Slf4j
@Getter
@Configuration
public class EmailConfig {

    @Value("${mail.enabled:false}")
    private boolean enabled;

    @Value("${mail.host:}")
    private String host;

    @Value("${mail.port:587}")
    private int port;

    @Value("${mail.username:}")
    private String username;

    @Value("${mail.password:}")
    private String password;

    @Value("${mail.from:}")
    private String from;

    @Value("${mail.from-name:}")
    private String fromName;

    @Value("${mail.ssl-enable:true}")
    private boolean sslEnable;

    @Value("${mail.start-tls-enable:true}")
    private boolean startTlsEnable;

    /**
     * 创建邮件发送器
     */
    @Bean
    public JavaMailSender javaMailSender() {
        if (!enabled) {
            log.info("邮件服务未启用 (mail.enabled=false)");
            return new JavaMailSenderImpl();
        }

        log.info("邮件服务已启用: host={}, username={}, from={}", host, username, from);

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        mailSender.setDefaultEncoding("UTF-8");

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", String.valueOf(sslEnable));
        props.put("mail.smtp.starttls.enable", String.valueOf(startTlsEnable));
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        return mailSender;
    }
}
