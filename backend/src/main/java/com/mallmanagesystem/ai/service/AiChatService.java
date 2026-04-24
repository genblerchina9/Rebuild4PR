package com.mallmanagesystem.ai.service;

import com.mallmanagesystem.ai.dto.AiChatResponse;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI对话编排服务接口
 * <p>
 * 负责对话的完整编排：会话管理、System Prompt 构建、
 * Function Calling 循环、消息持久化。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
public interface AiChatService {

    /**
     * 同步对话
     *
     * @param userId    用户ID
     * @param sessionId 会话ID（为空时创建新会话）
     * @param content   用户输入内容
     * @return AI对话响应
     */
    AiChatResponse chat(Long userId, Long sessionId, String content);

    /**
     * SSE流式对话
     *
     * @param userId    用户ID
     * @param sessionId 会话ID（为空时创建新会话）
     * @param content   用户输入内容
     * @return SSE事件发射器
     */
    SseEmitter chatStream(Long userId, Long sessionId, String content);
}
