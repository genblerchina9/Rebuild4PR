package com.mallmanagesystem.sse;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.Map;

/**
 * SSE 控制器
 * <p>
 * 端点：
 * <ul>
 *   <li>{@code POST /sse/ticket} — 走标准 JWT 认证，颁发一次性短期票据（30s 有效期）</li>
 *   <li>{@code GET /sse/subscribe?ticket=xxx} — 用一次性票据建立 SSE 连接</li>
 * </ul>
 * 长期 JWT 不再出现在 URL 中，规避 Nginx access log / 浏览器历史 / 代理日志泄漏风险。
 * EventSource 不支持自定义 Header，所以采用"先用 Header 换 ticket，再用 ticket 连接"的两步流程。
 * </p>
 */
@Slf4j
@RestController
@RequestMapping("/sse")
@RequiredArgsConstructor
public class SseController {

    private final SseEmitterManager emitterManager;
    private final SseTicketService ticketService;

    /**
     * 颁发 SSE 一次性票据
     * <p>
     * 客户端用法：
     * <pre>
     * const { data } = await axios.post('/sse/ticket')
     * const source = new EventSource('/api/sse/subscribe?ticket=' + data.ticket)
     * </pre>
     * </p>
     */
    @PostMapping("/ticket")
    public Result<Map<String, Object>> issueTicket() {
        Long userId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();

        if (userId == null) {
            log.warn("SSE ticket 颁发失败: 当前请求未认证");
            return Result.error("未登录");
        }

        String ticket = ticketService.issueTicket(userId, username);
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("ticket", ticket);
        data.put("expiresIn", 30);
        return Result.success(data);
    }

    /**
     * SSE 订阅端点
     * <p>
     * 校验一次性 ticket（消费 + 过期检查），通过后从中取出 userId 注册 SseEmitter。
     * </p>
     *
     * @param ticket 一次性票据（来自 {@code POST /sse/ticket}）
     */
    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@RequestParam(value = "ticket", required = false) String ticket) {
        if (ticket == null || ticket.isEmpty()) {
            log.warn("SSE订阅失败: 缺少ticket参数");
            SseEmitter emitter = new SseEmitter(0L);
            emitter.completeWithError(new RuntimeException("缺少ticket参数"));
            return emitter;
        }

        SseTicketService.TicketEntry entry = ticketService.consumeTicket(ticket);
        if (entry == null) {
            log.warn("SSE订阅失败: ticket无效或已过期");
            SseEmitter emitter = new SseEmitter(0L);
            emitter.completeWithError(new RuntimeException("ticket无效或已过期"));
            return emitter;
        }

        log.info("SSE订阅成功: userId={}, username={}", entry.userId, entry.username);
        return emitterManager.createEmitter(entry.userId);
    }
}
