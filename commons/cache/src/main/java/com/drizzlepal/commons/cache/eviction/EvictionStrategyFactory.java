package com.drizzlepal.commons.cache.eviction;

/**
 * 淘汰策略工厂。
 */
public final class EvictionStrategyFactory {

    private EvictionStrategyFactory() {
    }

    /**
     * 按策略类型创建淘汰策略实例。
     *
     * @param policy
     *        淘汰策略
     * @return 策略实例
     */
    public static EvictionStrategy create(EvictionPolicy policy) {
        return switch (policy) {
            case LRU -> new LruEvictionStrategy();
            case LFU -> new LfuEvictionStrategy();
            case FIFO -> new FifoEvictionStrategy();
            case TTL -> new TtlEvictionStrategy();
        };
    }

}
