package com.drizzlepal.commons.logging.sink;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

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

    private final ConcurrentMap<String, Long> lastRecordTime = new ConcurrentHashMap<>();

    /**
     * 判断给定注解与请求路径是否应当记录操作审计。
     *
     * @param annotation 方法上的 {@link TraceLog} 注解，允许 {@code null}（视为总是记录）
     * @param path       请求路径（如 {@code /api/admin/logs/stats}），允许 {@code null}
     * @return {@code true} 应记录；{@code false} 跳过记录
     */
    public boolean shouldRecord(TraceLog annotation, String path) {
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
        // RATE_LIMIT：路径为空时不限流，直接记录
        if (path == null || path.isBlank()) {
            return true;
        }
        long now = System.currentTimeMillis();
        Long last = lastRecordTime.get(path);
        long intervalMs = annotation.rateLimitIntervalMs();
        if (last != null && now - last < intervalMs) {
            return false;
        }
        lastRecordTime.put(path, now);
        return true;
    }
}
