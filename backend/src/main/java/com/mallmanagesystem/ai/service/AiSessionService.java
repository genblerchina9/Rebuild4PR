package com.mallmanagesystem.ai.service;

import com.mallmanagesystem.ai.dto.AiSessionVO;
import com.mallmanagesystem.entity.AiChatMessage;
import com.mallmanagesystem.entity.AiChatSession;

import java.util.List;

/**
 * AI会话管理Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
public interface AiSessionService {

    /**
     * 创建新会话
     *
     * @param userId       用户ID
     * @param firstMessage 首条消息（用于生成标题）
     * @return 创建的会话
     */
    AiChatSession createSession(Long userId, String firstMessage);

    /**
     * 获取用户的会话列表（按更新时间倒序）
     *
     * @param userId 用户ID
     * @return 会话VO列表
     */
    List<AiSessionVO> getSessionList(Long userId);

    /**
     * 删除会话（物理删除会话及其所有消息）
     *
     * @param sessionId 会话ID
     * @param userId    用户ID（用于权限校验）
     */
    void deleteSession(Long sessionId, Long userId);

    /**
     * 获取会话历史消息（限制最近N条）
     *
     * @param sessionId 会话ID
     * @param userId    用户ID（用于权限校验）
     * @return 消息列表（按创建时间正序）
     */
    List<AiChatMessage> getSessionHistory(Long sessionId, Long userId);

    /**
     * 添加用户消息
     *
     * @param sessionId 会话ID
     * @param content   消息内容
     */
    void addUserMessage(Long sessionId, String content);

    /**
     * 添加AI回复消息
     *
     * @param sessionId    会话ID
     * @param content      回复内容
     * @param functionCalls 调用的Function列表(JSON)
     * @param tokensUsed   消耗的Token数
     * @param model        使用的模型
     */
    void addAssistantMessage(Long sessionId, String content, String functionCalls, Integer tokensUsed, String model);

    /**
     * 获取会话
     *
     * @param sessionId 会话ID
     * @return 会话实体
     */
    AiChatSession getSession(Long sessionId);

    /**
     * 更新会话标题
     *
     * @param sessionId 会话ID
     * @param title     新标题
     */
    void updateSessionTitle(Long sessionId, String title);
}
