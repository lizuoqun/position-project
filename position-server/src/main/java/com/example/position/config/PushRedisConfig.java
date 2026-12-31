package com.example.position.config;

import com.example.position.service.PositionPushService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * SSE 实时推送的 Redis Pub/Sub 订阅配置。
 *
 * <p>Kafka 位置消息由单消费组消费，只会落到一台实例；为了让任意实例上的 SSE 连接都能收到位置变化，
 * 入库后统一 PUBLISH 到 {@link PositionPushService#CHANNEL}，每个实例都订阅该频道并更新本地缓存。</p>
 */
@Configuration
@RequiredArgsConstructor
public class PushRedisConfig {

    private final PositionPushService positionPushService;

    @Bean
    public RedisMessageListenerContainer pushMessageListenerContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(positionPushService, new ChannelTopic(PositionPushService.CHANNEL));
        return container;
    }
}
