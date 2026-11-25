package com.drizzlepal.commons.logging.sink;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.aspectj.lang.Signature;

import com.drizzlepal.commons.logging.annotation.TraceLog;

/**
 * 操作审计记录策略检查器：根据 {@link TraceLog} 注解声明的 {@link RecordPolicy}
 * 判断当前请求是否应当记录操作审计日志。
 *
 * <p>
 * {@link RecordPolicy#NEVER} 直接拒绝记录；{@link RecordPolicy#RATE_LIMIT}
 * 按请求路径维护最后记录时刻，在配置间隔内只记录一次，避免站长大屏等高频轮询接口 产生大量无意义的操作审计日志。由
 * {@code commons/logging} 的自动装配类注册为容器单例， 限流状态跨模块共享。
 */
public class RecordPolicyChecker {

    /** 最近记录时间表的最大 key 数量，超过后触发过期清理。 */
    private static final int MAX_TRACKED_KEYS = 4096;

    /** 超过该时间未再记录的 key 视为过期，可被清理。 */
    private static final long STALE_MILLIS = 600_000L;

    /** 各请求路径最后记录操作审计日志的时间戳，用于按路径限速。 */
    private final ConcurrentMap<String, Long> lastRecordTime = new ConcurrentHashMap<>();

    /**
     * 判断当前请求是否应当记录操作审计日志。
     *
     * @param annotation 方法上的 {@link TraceLog} 注解，为 {@code null} 时表示无需拦截
     * @param signature  当前执行方法的签名，用于提取请求路径
     * @return 是否应当记录操作审计日志
     */
    public boolean shouldRecord(TraceLog annotation, Signature signature) {
        if (annotation == null) {
            return true;
        }
        RecordPolicy policy = annotation.recordPolicy();
        if (policy == RecordPolicy.ALWAYS) {
            return true;
        }
        if (policy == RecordPolicy.NEVER) {
            return false;
        }
        String path = signature.toLongString();
        long now = System.currentTimeMillis();
        Long last = lastRecordTime.get(path);
        long intervalMs = annotation.rateLimitIntervalMs();
        if (last != null && now - last < intervalMs) {
            return false;
        }
        lastRecordTime.put(path, now);
        pruneIfNeeded(now);
        return true;
    }

    /** 容量超限时清理过期 key，避免长期运行内存膨胀。 */
    private void pruneIfNeeded(long now) {
        if (lastRecordTime.size() <= MAX_TRACKED_KEYS) {
            return;
        }
        lastRecordTime.entrySet().removeIf(entry -> now - entry.getValue() > STALE_MILLIS);
    }
}
