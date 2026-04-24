package com.mallmanagesystem.ai.dto;

import lombok.Data;

/**
 * AI对话请求DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
public class AiChatRequest {

    /**
     * 会话ID（为空时创建新会话）
     */
    private Long sessionId;

    /**
     * 用户输入内容
     */
    private String content;
}
