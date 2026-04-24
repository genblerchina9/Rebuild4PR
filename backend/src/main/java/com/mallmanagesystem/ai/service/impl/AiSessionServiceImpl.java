package com.mallmanagesystem.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.ai.config.AiProperties;
import com.mallmanagesystem.ai.dto.AiSessionVO;
import com.mallmanagesystem.ai.service.AiSessionService;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.AiChatMessage;
import com.mallmanagesystem.entity.AiChatSession;
import com.mallmanagesystem.mapper.AiChatMessageMapper;
import com.mallmanagesystem.mapper.AiChatSessionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * AI会话管理Service实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiSessionServiceImpl implements AiSessionService {

    private final AiChatSessionMapper sessionMapper;
    private final AiChatMessageMapper messageMapper;
    private final AiProperties aiProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AiChatSession createSession(Long userId, String firstMessage) {
        if (userId == null) {
            throw BusinessException.badRequest("用户ID不能为空");
        }

        // 检查用户会话数量，超出限制则删除最旧的
        int maxPerUser = aiProperties.getSession().getMaxPerUser();
        LambdaQueryWrapper<AiChatSession> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.eq(AiChatSession::getUserId, userId)
                .orderByAsc(AiChatSession::getUpdatedAt);
        List<AiChatSession> existingSessions = sessionMapper.selectList(countWrapper);

        if (existingSessions.size() >= maxPerUser) {
            // 删除最旧的会话及其消息
            int toDelete = existingSessions.size() - maxPerUser + 1;
            for (int i = 0; i < toDelete; i++) {
                AiChatSession oldest = existingSessions.get(i);
                deleteSessionInternal(oldest.getId());
                log.info("用户会话数超限，删除最旧会话, userId: {}, sessionId: {}", userId, oldest.getId());
            }
        }

        // 创建新会话
        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        // 从首条消息截取前20字符作为标题
        if (firstMessage != null && firstMessage.length() > 20) {
            session.setTitle(firstMessage.substring(0, 20));
        } else if (firstMessage != null) {
            session.setTitle(firstMessage);
        } else {
            session.setTitle("新会话");
        }

        sessionMapper.insert(session);
        log.info("创建AI会话, userId: {}, sessionId: {}", userId, session.getId());
        return session;
    }

    @Override
    public List<AiSessionVO> getSessionList(Long userId) {
        if (userId == null) {
            throw BusinessException.badRequest("用户ID不能为空");
        }

        LambdaQueryWrapper<AiChatSession> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiChatSession::getUserId, userId)
                .orderByDesc(AiChatSession::getUpdatedAt);

        List<AiChatSession> sessions = sessionMapper.selectList(queryWrapper);

        List<AiSessionVO> voList = new ArrayList<>();
        for (AiChatSession session : sessions) {
            voList.add(AiSessionVO.builder()
                    .id(session.getId())
                    .title(session.getTitle())
                    .createdAt(session.getCreatedAt())
                    .updatedAt(session.getUpdatedAt())
                    .build());
        }
        return voList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSession(Long sessionId, Long userId) {
        if (sessionId == null) {
            throw BusinessException.badRequest("会话ID不能为空");
        }
        if (userId == null) {
            throw BusinessException.badRequest("用户ID不能为空");
        }

        // 验证会话属于该用户
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw BusinessException.notFound("会话不存在");
        }
        if (!session.getUserId().equals(userId)) {
            throw BusinessException.badRequest("无权删除该会话");
        }

        deleteSessionInternal(sessionId);
        log.info("删除AI会话, userId: {}, sessionId: {}", userId, sessionId);
    }

    @Override
    public List<AiChatMessage> getSessionHistory(Long sessionId, Long userId) {
        if (sessionId == null) {
            throw BusinessException.badRequest("会话ID不能为空");
        }
        if (userId == null) {
            throw BusinessException.badRequest("用户ID不能为空");
        }

        // 验证会话属于该用户
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw BusinessException.notFound("会话不存在");
        }
        if (!session.getUserId().equals(userId)) {
            throw BusinessException.badRequest("无权访问该会话");
        }

        int maxHistory = aiProperties.getSession().getMaxHistory();

        // 查询最近N条消息，按创建时间正序
        LambdaQueryWrapper<AiChatMessage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AiChatMessage::getSessionId, sessionId)
                .orderByDesc(AiChatMessage::getCreatedAt)
                .last("LIMIT " + maxHistory);

        List<AiChatMessage> messages = messageMapper.selectList(queryWrapper);

        // 反转为时间正序
        List<AiChatMessage> result = new ArrayList<>(messages);
        java.util.Collections.reverse(result);
        return result;
    }

    @Override
    public void addUserMessage(Long sessionId, String content) {
        if (sessionId == null) {
            throw BusinessException.badRequest("会话ID不能为空");
        }
        if (content == null || content.trim().isEmpty()) {
            throw BusinessException.badRequest("消息内容不能为空");
        }

        AiChatMessage message = new AiChatMessage();
        message.setSessionId(sessionId);
        message.setRole("user");
        message.setContent(content);
        messageMapper.insert(message);

        // 更新会话的updatedAt
        updateSessionTimestamp(sessionId);
    }

    @Override
    public void addAssistantMessage(Long sessionId, String content, String functionCalls, Integer tokensUsed, String model) {
        if (sessionId == null) {
            throw BusinessException.badRequest("会话ID不能为空");
        }

        AiChatMessage message = new AiChatMessage();
        message.setSessionId(sessionId);
        message.setRole("assistant");
        message.setContent(content);
        message.setFunctionCalls(functionCalls);
        message.setTokensUsed(tokensUsed);
        message.setModel(model);
        messageMapper.insert(message);

        // 更新会话的updatedAt
        updateSessionTimestamp(sessionId);
    }

    @Override
    public AiChatSession getSession(Long sessionId) {
        if (sessionId == null) {
            return null;
        }
        return sessionMapper.selectById(sessionId);
    }

    @Override
    public void updateSessionTitle(Long sessionId, String title) {
        if (sessionId == null) {
            throw BusinessException.badRequest("会话ID不能为空");
        }

        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw BusinessException.notFound("会话不存在");
        }

        session.setTitle(title);
        sessionMapper.updateById(session);
    }

    // ========================================
    // 内部方法
    // ========================================

    /**
     * 物理删除会话及其所有消息
     */
    private void deleteSessionInternal(Long sessionId) {
        // 删除该会话的所有消息
        LambdaQueryWrapper<AiChatMessage> messageWrapper = new LambdaQueryWrapper<>();
        messageWrapper.eq(AiChatMessage::getSessionId, sessionId);
        messageMapper.delete(messageWrapper);

        // 删除会话本身
        sessionMapper.deleteById(sessionId);
    }

    /**
     * 更新会话的updatedAt时间戳
     */
    private void updateSessionTimestamp(Long sessionId) {
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session != null) {
            session.setUpdatedAt(java.time.LocalDateTime.now());
            sessionMapper.updateById(session);
        }
    }
}
