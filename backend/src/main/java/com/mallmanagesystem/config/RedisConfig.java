package com.mallmanagesystem.config;

// import org.springframework.cache.CacheManager;
// import org.springframework.cache.annotation.EnableCaching;
// import org.springframework.context.annotation.Bean;
// import org.springframework.context.annotation.Configuration;
// import org.springframework.data.redis.cache.RedisCacheConfiguration;
// import org.springframework.data.redis.cache.RedisCacheManager;
// import org.springframework.data.redis.connection.RedisConnectionFactory;
// import org.springframework.data.redis.core.RedisTemplate;
// import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
// import org.springframework.data.redis.serializer.StringRedisSerializer;

// import java.time.Duration;

/**
 * Redis缓存配置类 - 临时禁用以解决Redis连接问题
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-30
 */
// @Configuration
// @EnableCaching
public class RedisConfig {

    /**
     * 配置RedisTemplate - 已临时禁用
     */
    // @Bean
    // public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
    //     RedisTemplate<String, Object> template = new RedisTemplate<>();
    //     template.setConnectionFactory(connectionFactory);

    //     // 设置key序列化方式
    //     template.setKeySerializer(new StringRedisSerializer());
    //     template.setHashKeySerializer(new StringRedisSerializer());

    //     // 设置value序列化方式
    //     template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
    //     template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());

    //     template.afterPropertiesSet();
    //     return template;
    // }

    /**
     * 配置缓存管理器 - 已临时禁用
     */
    // @Bean
    // public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
    //     // 简化配置，使用默认序列化
    //     RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
    //             .entryTtl(Duration.ofMinutes(30)) // 设置缓存有效期半小时
    //             .disableCachingNullValues(); // 不缓存空值

    //     return RedisCacheManager.builder(connectionFactory)
    //             .cacheDefaults(config)
    //             .build();
    // }
}