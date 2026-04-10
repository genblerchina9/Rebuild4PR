package com.mallmanagesystem.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE 一次性票据服务
 * <p>
 * 解决 EventSource 不支持自定义 Header 导致 JWT 必须放在 URL query 中的安全问题。
 * <ol>
 *   <li>前端登录后调用 {@code POST /sse/ticket}（走 Authorization Header），获取一次性 ticket</li>
 *   <li>前端用 ticket 建立 SSE 连接：{@code new EventSource('/api/sse/subscribe?ticket=xxx')}</li>
 *   <li>后端校验 ticket（一次性消费 + 30 秒有效期），从中取出 userId 完成订阅</li>
 * </ol>
 * 即使 ticket 出现在 Nginx access log / 浏览器历史中，由于已被消费或快速过期也无利用价值，
 * 长期 JWT 不再随 URL 泄漏。
 * </p>
 */
@Slf4j
@Service
public class SseTicketService {

    /** Ticket 有效期（毫秒） */
    private static final long TICKET_TTL_MILLIS = 30_000L;

    /** ticket → 票据条目映射 */
    private final ConcurrentHashMap<String, TicketEntry> tickets = new ConcurrentHashMap<String, TicketEntry>();

    /**
     * 颁发一张新 ticket
     *
     * @param userId   用户ID
     * @param username 用户名（仅用于日志）
     * @return ticket 字符串（UUID）
     */
    public String issueTicket(Long userId, String username) {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        long expireAt = System.currentTimeMillis() + TICKET_TTL_MILLIS;
        tickets.put(ticket, new TicketEntry(userId, username, expireAt));
        log.debug("SSE ticket 颁发: userId={}, username={}, ttl={}ms", userId, username, TICKET_TTL_MILLIS);
        return ticket;
    }

    /**
     * 消费 ticket（一次性）
     * <p>
     * 成功返回票据条目，失败（不存在/已过期）返回 null。
     * 无论成功失败，ticket 都会被从存储中移除。
     * </p>
     *
     * @param ticket ticket 字符串
     * @return 票据条目或 null
     */
    public TicketEntry consumeTicket(String ticket) {
        if (ticket == null || ticket.isEmpty()) {
            return null;
        }
        TicketEntry entry = tickets.remove(ticket);
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() > entry.expireAt) {
            log.debug("SSE ticket 已过期: userId={}", entry.userId);
            return null;
        }
        return entry;
    }

    /**
     * 定时清理过期 ticket（每分钟一次）
     * <p>
     * 票据本身已带过期校验，定时清理仅用于回收内存，避免长期堆积未消费的过期票据。
     * </p>
     */
    @Scheduled(fixedDelay = 60_000L)
    public void cleanExpired() {
        if (tickets.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        int removed = 0;
        Iterator<Map.Entry<String, TicketEntry>> it = tickets.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, TicketEntry> e = it.next();
            if (now > e.getValue().expireAt) {
                it.remove();
                removed++;
            }
        }
        if (removed > 0) {
            log.debug("SSE ticket 定时清理: removed={}, remaining={}", removed, tickets.size());
        }
    }

    /**
     * 票据条目
     */
    public static class TicketEntry {
        public final Long userId;
        public final String username;
        public final long expireAt;

        public TicketEntry(Long userId, String username, long expireAt) {
            this.userId = userId;
            this.username = username;
            this.expireAt = expireAt;
        }
    }
}
