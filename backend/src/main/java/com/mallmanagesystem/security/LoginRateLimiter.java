package com.mallmanagesystem.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 登录限流与账号锁定（进程内 Caffeine 实现）。
 *
 * 三层防护：
 *   1. IP 维度：5 次/分钟（防单 IP 暴力扫密码）
 *   2. 账号维度：10 次/小时（防分布式攻击同一账号）
 *   3. 账号锁定：连续失败 {@value #LOCK_THRESHOLD} 次后锁定 {@value #LOCK_DURATION_MINUTES} 分钟
 *
 * 失败计数清零时机：登录成功；锁定到期；失败计数自身 30 分钟滑动窗口过期。
 *
 * 选用 Caffeine 而非 Redis 的原因：
 *   - Redis 公网部署时连接不稳定，频繁断连会导致限流失效
 *   - 限流是进程内的安全策略，不需要跨实例共享（多实例时各自独立计数也能起到防护作用）
 *   - 单点故障少：进程在则限流在
 */
@Slf4j
@Component
public class LoginRateLimiter {

    private static final int IP_LIMIT_PER_MINUTE = 5;
    private static final int ACCOUNT_LIMIT_PER_HOUR = 10;
    private static final int LOCK_THRESHOLD = 5;
    private static final long LOCK_DURATION_MINUTES = 30;
    private static final long FAIL_WINDOW_MINUTES = 30;
    private static final long MAX_CACHE_SIZE = 50_000L;

    /** IP 每分钟计数：key = ip + ":" + yyyyMMddHHmm */
    private final Cache<String, AtomicInteger> ipCounter = Caffeine.newBuilder()
            .expireAfterWrite(70, TimeUnit.SECONDS)
            .maximumSize(MAX_CACHE_SIZE)
            .build();

    /** 账号每小时计数：key = username + ":" + yyyyMMddHH */
    private final Cache<String, AtomicInteger> accountCounter = Caffeine.newBuilder()
            .expireAfterWrite(70, TimeUnit.MINUTES)
            .maximumSize(MAX_CACHE_SIZE)
            .build();

    /** 账号失败计数（30 分钟滑动窗口）：key = username */
    private final Cache<String, AtomicInteger> failCounter = Caffeine.newBuilder()
            .expireAfterWrite(FAIL_WINDOW_MINUTES, TimeUnit.MINUTES)
            .maximumSize(MAX_CACHE_SIZE)
            .build();

    /** 账号锁定到期时间戳（毫秒）：key = username */
    private final Cache<String, Long> lockUntil = Caffeine.newBuilder()
            .expireAfterWrite(LOCK_DURATION_MINUTES + 1, TimeUnit.MINUTES)
            .maximumSize(MAX_CACHE_SIZE)
            .build();

    /**
     * 登录前置检查。返回 PASS 表示放行；其他情况由调用方抛业务异常并阻止登录。
     */
    public CheckResult check(String username, String clientIp) {
        // 1. 账号锁定检查（最高优先级）
        if (username != null) {
            Long until = lockUntil.getIfPresent(username);
            if (until != null && System.currentTimeMillis() < until) {
                long remainMs = until - System.currentTimeMillis();
                long remainMin = Math.max(1, (remainMs + 59_999) / 60_000);
                log.warn("登录被拒：账号 {} 已锁定，剩余 {} 分钟", username, remainMin);
                return CheckResult.locked(remainMin);
            }
            // 锁定到期则清除
            if (until != null && System.currentTimeMillis() >= until) {
                lockUntil.invalidate(username);
            }
        }

        // 2. IP 限流（每分钟）
        if (clientIp != null) {
            String key = clientIp + ":" + currentMinute();
            AtomicInteger counter = ipCounter.get(key, k -> new AtomicInteger(0));
            int n = counter == null ? 1 : counter.incrementAndGet();
            if (n > IP_LIMIT_PER_MINUTE) {
                log.warn("登录被拒：IP {} 每分钟超限，count={}", clientIp, n);
                return CheckResult.tooMany("尝试过于频繁，请稍后再试");
            }
        }

        // 3. 账号限流（每小时）
        if (username != null) {
            String key = username + ":" + currentHour();
            AtomicInteger counter = accountCounter.get(key, k -> new AtomicInteger(0));
            int n = counter == null ? 1 : counter.incrementAndGet();
            if (n > ACCOUNT_LIMIT_PER_HOUR) {
                log.warn("登录被拒：账号 {} 每小时超限，count={}", username, n);
                return CheckResult.tooMany("尝试过于频繁，请稍后再试");
            }
        }

        return CheckResult.pass();
    }

    /**
     * 登录失败时调用。累计失败次数，达到阈值则锁定账号。
     */
    public void recordFailure(String username) {
        if (username == null) return;
        AtomicInteger counter = failCounter.get(username, k -> new AtomicInteger(0));
        int n = counter == null ? 1 : counter.incrementAndGet();
        log.debug("账号 {} 失败计数：{}", username, n);
        if (n >= LOCK_THRESHOLD) {
            long until = System.currentTimeMillis() + LOCK_DURATION_MINUTES * 60_000L;
            lockUntil.put(username, until);
            failCounter.invalidate(username);
            log.warn("账号 {} 连续失败 {} 次，已锁定 {} 分钟", username, n, LOCK_DURATION_MINUTES);
        }
    }

    /**
     * 登录成功时调用，清零该账号失败计数和锁定状态。
     */
    public void recordSuccess(String username) {
        if (username == null) return;
        failCounter.invalidate(username);
        lockUntil.invalidate(username);
    }

    private String currentMinute() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
    }

    private String currentHour() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHH"));
    }

    /**
     * 检查结果。
     */
    public static class CheckResult {
        private final boolean allowed;
        private final boolean locked;
        private final long lockRemainMinutes;
        private final String message;

        private CheckResult(boolean allowed, boolean locked, long lockRemainMinutes, String message) {
            this.allowed = allowed;
            this.locked = locked;
            this.lockRemainMinutes = lockRemainMinutes;
            this.message = message;
        }

        public static CheckResult pass() {
            return new CheckResult(true, false, 0, null);
        }

        public static CheckResult tooMany(String msg) {
            return new CheckResult(false, false, 0, msg);
        }

        public static CheckResult locked(long remainMinutes) {
            return new CheckResult(false, true, remainMinutes,
                    "账号已被临时锁定，请 " + remainMinutes + " 分钟后重试");
        }

        public boolean isAllowed() { return allowed; }
        public boolean isLocked() { return locked; }
        public long getLockRemainMinutes() { return lockRemainMinutes; }
        public String getMessage() { return message; }
    }
}
