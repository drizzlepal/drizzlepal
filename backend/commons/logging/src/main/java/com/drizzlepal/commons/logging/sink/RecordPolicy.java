package com.drizzlepal.commons.logging.sink;

/**
 * 操作审计记录策略：控制 {@link TraceLog} 标注的方法是否记录操作审计日志。
 * <ul>
 * <li>{@link #ALWAYS}：总是记录（默认，保持既有行为）。</li>
 * <li>{@link #NEVER}：从不记录，适用于站长大屏等高频轮询取数接口。</li>
 * <li>{@link #RATE_LIMIT}：限流记录，在 {@link TraceLog#rateLimitIntervalMs()} 声明的间隔内
 * 只记录一次，既留痕又不刷屏。</li>
 * </ul>
 */
public enum RecordPolicy {
    /** 总是记录（默认，保持既有行为）。 */
    ALWAYS,
    /** 从不记录，适用于站长大屏等高频轮询取数接口。 */
    NEVER,
    /** 限流记录，在 {@link TraceLog#rateLimitIntervalMs()} 声明的间隔内只记录一次，既留痕又不刷屏。 */
    RATE_LIMIT
}
