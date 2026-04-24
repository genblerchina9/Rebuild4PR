package com.mallmanagesystem.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {
    private boolean enabled = false;
    private LlmConfig llm = new LlmConfig();
    private RateLimitConfig rateLimit = new RateLimitConfig();
    private SessionConfig session = new SessionConfig();
    private CacheConfig cache = new CacheConfig();

    @Data
    public static class LlmConfig {
        private String provider = "openai";
        private String apiKey;
        private String baseUrl = "https://api.openai.com/v1";
        private String model = "gpt-4o-mini";
        private String modelComplex = "gpt-4o";
        private int maxTokens = 2048;
        private double temperature = 0.3;
        private int connectTimeout = 10000;
        private int readTimeout = 60000;
        /** 是否启用思考分离（适用于MiniMax-M2等思考型模型） */
        private boolean reasoningSplit = false;
    }

    @Data
    public static class RateLimitConfig {
        private int dailyPerUser = 100;
        private int minutePerUser = 10;
    }

    @Data
    public static class SessionConfig {
        private int maxPerUser = 10;
        private int maxHistory = 20;
        private int expireHours = 24;
    }

    @Data
    public static class CacheConfig {
        private boolean enabled = true;
        private int ttlMinutes = 5;
    }
}
