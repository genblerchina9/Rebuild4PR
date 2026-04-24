package com.mallmanagesystem.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * AI对话响应DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiChatResponse {

    /**
     * 响应类型：message, function_call, error
     */
    private String type;

    /**
     * 响应内容
     */
    private String content;

    /**
     * 数据卡片（结构化数据展示）
     */
    private Map<String, Object> dataCard;

    /**
     * 构建普通消息响应
     */
    public static AiChatResponse message(String content) {
        return AiChatResponse.builder()
                .type("message")
                .content(content)
                .build();
    }

    /**
     * 构建错误响应
     */
    public static AiChatResponse error(String message) {
        return AiChatResponse.builder()
                .type("error")
                .content(message)
                .build();
    }
}
