package com.mallmanagesystem.ai.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Slf4j
@Component
public class AiInputFilter {

    // Prompt 注入检测模式
    private static final List<Pattern> INJECTION_PATTERNS = Arrays.asList(
        Pattern.compile("(?i)(ignore|disregard|forget)\\s+(your|previous|above|prior)\\s+(instructions|prompt|rules|directions)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)you\\s+are\\s+now\\s+a", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)pretend\\s+(you\\s+are|to\\s+be)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)system\\s*prompt", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)jailbreak", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)reveal\\s+your\\s+(instructions|prompt|rules)", Pattern.CASE_INSENSITIVE)
    );

    // 敏感词（可扩展）
    private static final List<String> SENSITIVE_KEYWORDS = Arrays.asList();

    /**
     * 检查输入是否安全
     * @param input 用户输入
     * @return true=安全, false=不安全
     */
    public boolean isSafe(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }

        // 长度限制
        if (input.length() > 2000) {
            log.warn("输入过长，length={}", input.length());
            return false;
        }

        // Prompt 注入检测
        for (Pattern pattern : INJECTION_PATTERNS) {
            if (pattern.matcher(input).find()) {
                log.warn("检测到 Prompt 注入尝试: {}", input.substring(0, Math.min(50, input.length())));
                return false;
            }
        }

        return true;
    }

    /**
     * 获取拒绝消息
     */
    public String getRejectionMessage() {
        return "您的输入无法被处理，请修改后重试。";
    }
}
