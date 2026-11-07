package com.drizzlepal.commons.cache.message;

import java.io.IOException;
import java.util.function.Consumer;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 缓存失效广播监听器：收到消息后回调本地 L1 失效动作；忽略发送方为本实例的消息。
 */
public class CacheInvalidationListener implements MessageListener {

    /**
     * Redis 模板，key 为 String，value 为 byte[]，用于订阅失效广播频道。
     */
    private final RedisTemplate<String, byte[]> redisTemplate;

    /**
     * 本地失效处理回调，收到广播后执行本地 L1 失效动作。
     */
    private final Consumer<CacheInvalidationMessage> handler;

    /**
     * JSON 对象映射器，用于反序列化收到的失效消息。
     */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 本实例标识，用于忽略发送方为本实例的广播消息（避免自我失效）。
     */
    private final String selfId;

    /**
     * 构造失效广播监听器。
     *
     * @param redisTemplate
     *        Redis 模板（byte[] 消息体直接反序列化，模板仅用于透传类型）
     * @param selfId
     *        本实例标识
     * @param handler
     *        本地失效处理动作
     */
    public CacheInvalidationListener(RedisTemplate<String, byte[]> redisTemplate, String selfId,
            Consumer<CacheInvalidationMessage> handler) {
        this.redisTemplate = redisTemplate;
        this.selfId = selfId;
        this.handler = handler;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            CacheInvalidationMessage invalidation = objectMapper.readValue(message.getBody(),
                    CacheInvalidationMessage.class);
            if (selfId.equals(invalidation.getSenderId())) {
                return;
            }
            handler.accept(invalidation);
        } catch (IOException ex) {
            // 非法消息直接丢弃
        }
    }

}
