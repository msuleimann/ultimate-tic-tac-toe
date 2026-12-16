package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Configuration class for application-wide beans related to Redis and JSON processing.
 */

@Configuration
public class AppConfig {

    // ObjectMapper bean to handle JSON serialization

    /**
     *
     * Creates and configures an {@link ObjectMapper} bean.
     * This object mapper is customized to support Java 8 Date/Time types.
     *
     * @return a configured {@link ObjectMapper} instance
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule()); // Support for Java 8 Date/Time types
        return mapper;
    }

    // RedisTemplate bean for Redis operations

    /**
     * Creates a {@link RedisTemplate} bean to handle Redis operations.
     * Configures the template to use {@link StringRedisSerializer} for keys and
     * {@link GenericJackson2JsonRedisSerializer} for values.
     *
     * @param connectionFactory the Redis connection factory
     * @return a configured {@link RedisTemplate} instance
     */

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }

    /**
     * Creates a {@link RedisMessageListenerContainer} bean to listen for Redis messages
     * on a specific channel.
     *
     * @param connectionFactory the Redis connection factory
     * @param listenerAdapter   the message listener adapter
     * @param topic             the Redis topic to subscribe to
     * @return a configured {@link RedisMessageListenerContainer} instance
     */

    @Bean
    public RedisMessageListenerContainer redisContainer(RedisConnectionFactory connectionFactory,
                                                        MessageListenerAdapter listenerAdapter,
                                                        ChannelTopic topic) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listenerAdapter, topic);
        return container;
    }

    /**
     * Creates a {@link MessageListenerAdapter} bean that delegates message handling
     * to the specified {@link GameWebSocketHandler} method.
     *
     * @param handler the WebSocket handler that processes Redis messages
     * @return a configured {@link MessageListenerAdapter} instance
     */

    @Bean
    public MessageListenerAdapter listenerAdapter(GameWebSocketHandler handler) {
        return new MessageListenerAdapter(handler, "onRedisMessage");
    }

    /**
     * Defines a {@link ChannelTopic} bean that represents the Redis topic used
     * for game-related notifications.
     *
     * @return a {@link ChannelTopic} instance for "game-notifications"
     */

    @Bean
    public ChannelTopic topic() {
        return new ChannelTopic("game-notifications");
    }
}
