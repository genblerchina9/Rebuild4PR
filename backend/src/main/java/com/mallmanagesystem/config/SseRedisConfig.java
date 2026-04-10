package com.mallmanagesystem.config;

import com.mallmanagesystem.sse.SseRedisSubscriber;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

/**
 * SSE Redis 订阅配置
 * <p>
 * 配置两个 Redis Pub/Sub 频道：
 * <ul>
 *   <li>sse:notify — 点对点通知（所有实例订阅，仅持有目标用户的实例推送）</li>
 *   <li>sse:broadcast — 广播（所有实例向本地所有连接推送）</li>
 * </ul>
 * </p>
 */
@Configuration
@RequiredArgsConstructor
public class SseRedisConfig {

    private final SseRedisSubscriber sseRedisSubscriber;

    /** 点对点通知频道 */
    public static final String CHANNEL_NOTIFY = "sse:notify";

    /** 广播频道 */
    public static final String CHANNEL_BROADCAST = "sse:broadcast";

    @Bean
    public RedisMessageListenerContainer sseRedisContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        // 订阅点对点频道
        container.addMessageListener(
                new MessageListenerAdapter(sseRedisSubscriber),
                new ChannelTopic(CHANNEL_NOTIFY)
        );

        // 订阅广播频道
        container.addMessageListener(
                new MessageListenerAdapter(sseRedisSubscriber),
                new ChannelTopic(CHANNEL_BROADCAST)
        );

        return container;
    }
}
