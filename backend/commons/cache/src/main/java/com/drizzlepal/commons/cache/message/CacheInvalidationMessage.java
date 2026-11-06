package com.drizzlepal.commons.cache.message;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 缓存失效广播消息（L1 失效传播）。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CacheInvalidationMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 缓存区域名。 */
    private String cacheName;

    /** 缓存键（clear 时为 null）。 */
    private String key;

    /** 是否整体清空事件。 */
    private boolean clearAll;

    /** 发送方标识（实例唯一，接收方忽略自身消息）。 */
    private String senderId;

    /**
     * 是否整体清空事件。
     *
     * @return 是否整体清空
     */
    public boolean getClearAll() {
        return clearAll;
    }

}
