package com.drizzlepal.commons.cache.message;

import java.io.Serializable;

/**
 * 缓存失效广播消息（L1 失效传播）。
 *
 * @param cacheName
 *        缓存区域名
 * @param key
 *        缓存键（clear 时为 null）
 * @param clearAll
 *        是否整体清空事件
 * @param senderId
 *        发送方标识（实例唯一，接收方忽略自身消息）
 */
public record CacheInvalidationMessage(String cacheName, String key, boolean clearAll,
        String senderId) implements Serializable {

    private static final long serialVersionUID = 1L;

}
