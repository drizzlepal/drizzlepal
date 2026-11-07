package com.drizzlepal.commons.cache.message;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 缓存失效广播发布器（Redis Pub/Sub，集群模式为广播语义）。
 */
public class CacheInvalidationPublisher {

    /**
     * Redis 模板，key 为 String，value 为 byte[]，用于发布失效广播。
     */
    private final org.springframework.data.redis.core.RedisTemplate<String, byte[]> redisTemplate;

    /**
     * JSON 对象映射器，用于序列化失效消息。
     */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 失效广播频道名。
     */
    private final String channel;

    /**
     * 构造失效广播发布器。
     *
     * @param redisTemplate
     *        Redis 模板（key=String，value=byte[]）
     * @param channel
     *        广播频道
     */
    public CacheInvalidationPublisher(org.springframework.data.redis.core.RedisTemplate<String, byte[]> redisTemplate,
            String channel) {
        this.redisTemplate = redisTemplate;
        this.channel = channel;
    }

    /**
     * 发布失效消息。
     *
     * @param message
     *        失效消息
     */
    public void publish(CacheInvalidationMessage message) {
        try {
            redisTemplate.convertAndSend(channel, objectMapper.writeValueAsBytes(message));
        } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException ex) {
            // 广播失败不阻断业务：本地短 TTL 兜底一致性
        }
    }

}
