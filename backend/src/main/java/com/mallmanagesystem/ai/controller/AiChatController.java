package com.mallmanagesystem.ai.controller;

import com.mallmanagesystem.ai.dto.AiChatRequest;
import com.mallmanagesystem.ai.dto.AiQuickCommand;
import com.mallmanagesystem.ai.dto.AiSessionVO;
import com.mallmanagesystem.ai.security.AiInputFilter;
import com.mallmanagesystem.ai.security.AiRateLimiter;
import com.mallmanagesystem.ai.service.AiChatService;
import com.mallmanagesystem.ai.service.AiQuickCommandService;
import com.mallmanagesystem.ai.service.AiSessionService;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.AiChatMessage;
import com.mallmanagesystem.entity.AiChatSession;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * AI对话Controller
 * <p>
 * 提供AI对话的SSE流式接口、会话管理、历史查询和快捷指令。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;
    private final AiSessionService aiSessionService;
    private final AiQuickCommandService aiQuickCommandService;
    private final AiRateLimiter aiRateLimiter;
    private final AiInputFilter aiInputFilter;

    // =================== 对话 ===================

    /**
     * SSE流式对话
     * <p>
     * 客户端通过 fetch + ReadableStream 消费 SSE 事件。
     * 请求体中 sessionId 为空时自动创建新会话。
     */
    @PostMapping(value = "/chat")
    @Log(module = "AI助手", function = "AI对话", description = "发送AI对话消息",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public ResponseEntity<SseEmitter> chat(@RequestBody AiChatRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("AI Controller chat: userId={}, content=[{}]", userId,
                request.getContent() != null ? request.getContent().length() : "null");

        if (userId == null) {
            log.warn("AI对话请求失败: 用户未认证");
            SseEmitter emitter = new SseEmitter(0L);
            try {
                emitter.send(SseEmitter.event().name("error").data("未登录", MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (Exception ignored) {
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_EVENT_STREAM)
                    .body(emitter);
        }

        String content = request.getContent();
        if (content == null || content.trim().isEmpty()) {
            log.warn("AI对话请求失败: 内容为空, userId={}", userId);
            SseEmitter emitter = new SseEmitter(0L);
            try {
                emitter.send(SseEmitter.event().name("error").data("消息内容不能为空", MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (Exception ignored) {
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_EVENT_STREAM)
                    .body(emitter);
        }

        // 速率限制检查
        if (!aiRateLimiter.allowRequest(userId)) {
            log.warn("AI对话请求被限流: userId={}", userId);
            SseEmitter emitter = new SseEmitter(0L);
            try {
                emitter.send(SseEmitter.event().name("error").data("请求过于频繁，请稍后再试", MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (Exception ignored) {
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_EVENT_STREAM)
                    .body(emitter);
        }

        // 输入安全检查（长度限制 + Prompt注入检测）
        if (!aiInputFilter.isSafe(content)) {
            log.warn("AI对话请求输入不安全: userId={}, reason={}", userId, aiInputFilter.getRejectionMessage());
            SseEmitter emitter = new SseEmitter(0L);
            try {
                emitter.send(SseEmitter.event().name("error").data(aiInputFilter.getRejectionMessage(), MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (Exception ignored) {
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_EVENT_STREAM)
                    .body(emitter);
        }

        log.info("AI对话请求: userId={}, sessionId={}", userId, request.getSessionId());
        SseEmitter emitter = aiChatService.chatStream(userId, request.getSessionId(), content.trim());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_EVENT_STREAM);
        headers.set("Cache-Control", "no-cache, no-transform");
        headers.set("Connection", "keep-alive");
        headers.set("X-Accel-Buffering", "no");
        return ResponseEntity.ok().headers(headers).body(emitter);
    }

    // =================== 会话管理 ===================

    /**
     * 获取当前用户的会话列表
     */
    @GetMapping("/sessions")
    public Result<List<AiSessionVO>> getSessionList() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.unauthorized("未登录");
            }
            List<AiSessionVO> sessions = aiSessionService.getSessionList(userId);
            return Result.success(sessions);
        } catch (Exception e) {
            log.error("获取AI会话列表失败", e);
            return Result.error("获取会话列表失败");
        }
    }

    /**
     * 新建会话
     * <p>
     * 请求体可选：{ "title": "xxx" } 或空body。
     * title 将作为 firstMessage 传入，用于自动生成会话标题。
     */
    @PostMapping("/sessions")
    @Log(module = "AI助手", function = "新建会话", description = "新建AI对话会话",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<AiChatSession> createSession(@RequestBody(required = false) java.util.Map<String, String> body) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.unauthorized("未登录");
            }
            String firstMessage = (body != null) ? body.get("title") : null;
            AiChatSession session = aiSessionService.createSession(userId, firstMessage);
            return Result.success(session);
        } catch (Exception e) {
            log.error("创建AI会话失败", e);
            return Result.error("创建会话失败");
        }
    }

    /**
     * 删除会话（物理删除会话及所有消息）
     */
    @DeleteMapping("/sessions/{id}")
    @Log(module = "AI助手", function = "删除会话", description = "删除AI对话会话",
            businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> deleteSession(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.unauthorized("未登录");
            }
            aiSessionService.deleteSession(id, userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("删除AI会话失败: sessionId={}", id, e);
            return Result.error("删除会话失败");
        }
    }

    // =================== 历史消息 ===================

    /**
     * 获取会话历史消息
     */
    @GetMapping("/sessions/{id}/history")
    public Result<List<AiChatMessage>> getSessionHistory(@PathVariable Long id) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.unauthorized("未登录");
            }
            List<AiChatMessage> messages = aiSessionService.getSessionHistory(id, userId);
            return Result.success(messages);
        } catch (Exception e) {
            log.error("获取AI会话历史失败: sessionId={}", id, e);
            return Result.error("获取会话历史失败");
        }
    }

    // =================== 快捷指令 ===================

    /**
     * 获取快捷指令列表
     */
    @GetMapping("/quick-commands")
    public Result<List<AiQuickCommand>> getQuickCommands() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.unauthorized("未登录");
            }
            List<AiQuickCommand> commands = aiQuickCommandService.getQuickCommands();
            return Result.success(commands);
        } catch (Exception e) {
            log.error("获取AI快捷指令失败", e);
            return Result.error("获取快捷指令失败");
        }
    }
}
