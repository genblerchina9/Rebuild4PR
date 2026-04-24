package com.mallmanagesystem.ai.security;

import com.mallmanagesystem.ai.config.AiProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiRateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final AiProperties properties;

    /**
     * 检查用户是否超过速率限制
     * @param userId 用户ID
     * @return true=允许, false=限流
     */
    public boolean allowRequest(Long userId) {
        if (userId == null) return false;

        // 每分钟限制
        String minuteKey = "ai:rate:minute:" + userId + ":" + getCurrentMinute();
        Long minuteCount = redisTemplate.opsForValue().increment(minuteKey, 1);
        if (minuteCount != null && minuteCount == 1) {
            redisTemplate.expire(minuteKey, 60, TimeUnit.SECONDS);
        }
        if (minuteCount != null && minuteCount > properties.getRateLimit().getMinutePerUser()) {
            log.warn("用户 {} 超过每分钟限制，count={}", userId, minuteCount);
            return false;
        }

        // 每日限制
        String dailyKey = "ai:rate:daily:" + userId + ":" + LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        Long dailyCount = redisTemplate.opsForValue().increment(dailyKey, 1);
        if (dailyCount != null && dailyCount == 1) {
            redisTemplate.expire(dailyKey, 1, TimeUnit.DAYS);
        }
        if (dailyCount != null && dailyCount > properties.getRateLimit().getDailyPerUser()) {
            log.warn("用户 {} 超过每日限制，count={}", userId, dailyCount);
            return false;
        }

        return true;
    }

    private String getCurrentMinute() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"));
    }
}
