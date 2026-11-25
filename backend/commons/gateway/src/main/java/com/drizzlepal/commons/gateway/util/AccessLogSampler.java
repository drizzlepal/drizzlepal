package com.drizzlepal.commons.gateway.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.drizzlepal.commons.gateway.config.GatewayProperties;

/**
 * 接口访问日志采样器：决定当前请求是否还需要写入 {@code trace.log} / 操作审计。
 *
 * <p>
 * 采样规则（优先级从高到低）：
 * </p>
 * <ol>
 * <li>4xx/5xx 响应永不采样，保证错误请求完整留痕；</li>
 * <li>命中 {@code access-log-exclude-paths} 的路径直接跳过（actuator、swagger、docs 等）；</li>
 * <li>命中 {@code access-log-rate-limit} 路径前缀时按配置间隔采样；</li>
 * <li>只读请求（GET/HEAD/OPTIONS）未命中前缀配置时，按 {@code access-log-read-only-interval-ms}
 * 统一采样，默认 5 秒，避免前端轮询把追踪日志刷爆。</li>
 * </ol>
 *
 * <p>
 * 采样器只维护内存中的“最近记录时间”，容量超限时清理过期 key，避免长期运行内存膨胀； 采样逻辑异常不影响业务请求，调用方需静默降级。
 * </p>
 */
public class AccessLogSampler {

    /** 最近记录时间表的最大 key 数量，超过后触发过期清理。 */
    private static final int MAX_TRACKED_KEYS = 4096;

    /** 超过该时间未再记录的 key 视为过期，可被清理。 */
    private static final long STALE_MILLIS = 600_000L;

    /** 只读 HTTP 方法：GET。 */
    private static final String METHOD_GET = "GET";

    /** 只读 HTTP 方法：HEAD。 */
    private static final String METHOD_HEAD = "HEAD";

    /** 只读 HTTP 方法：OPTIONS。 */
    private static final String METHOD_OPTIONS = "OPTIONS";

    /** 网关配置。 */
    private final GatewayProperties gatewayProperties;

    /** 各采样 key 最近一次记录的时间戳。 */
    private final ConcurrentHashMap<String, Long> lastRecordTime = new ConcurrentHashMap<>();

    /**
     * 构造采样器。
     *
     * @param gatewayProperties 网关配置
     */
    public AccessLogSampler(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties != null ? gatewayProperties : new GatewayProperties();
    }

    /**
     * 判断当前请求是否应跳过访问日志。
     *
     * @param path     请求路径
     * @param method   HTTP 方法
     * @param status   响应状态码
     * @param clientIp 客户端 IP
     * @param deviceId 设备标识
     * @return {@code true} 表示本次请求不再记录访问日志
     */
    public boolean shouldSkip(String path, String method, int status, String clientIp, String deviceId) {
        if (status >= 400) {
            return false;
        }
        String normalizedPath = path != null ? path : "";
        if (isExcluded(normalizedPath)) {
            return true;
        }
        String matchedPrefix = matchPrefix(normalizedPath);
        Long intervalMs = matchedPrefix != null ? gatewayProperties.getAccessLogRateLimit().get(matchedPrefix) : null;
        if (intervalMs == null) {
            if (!isReadMethod(method)) {
                return false;
            }
            intervalMs = gatewayProperties.getAccessLogReadOnlyIntervalMs();
            matchedPrefix = normalizedPath;
        }
        if (intervalMs == null || intervalMs <= 0) {
            return false;
        }
        return !tryAcquire(buildKey(normalizedPath, matchedPrefix, clientIp, deviceId), intervalMs);
    }

    /** 命中排除路径时直接跳过访问日志。 */
    private boolean isExcluded(String path) {
        String[] excludePaths = gatewayProperties.getAccessLogExcludePaths();
        if (excludePaths == null) {
            return false;
        }
        for (String prefix : excludePaths) {
            if (prefix != null && !prefix.isBlank() && path.startsWith(prefix.trim())) {
                return true;
            }
        }
        return false;
    }

    /** 返回命中的最长路径前缀；未命中返回 {@code null}。 */
    private String matchPrefix(String path) {
        Map<String, Long> rateLimitConfig = gatewayProperties.getAccessLogRateLimit();
        if (rateLimitConfig == null || rateLimitConfig.isEmpty()) {
            return null;
        }
        String matched = null;
        for (String prefix : rateLimitConfig.keySet()) {
            if (prefix != null && path.startsWith(prefix) && (matched == null || prefix.length() > matched.length())) {
                matched = prefix;
            }
        }
        return matched;
    }

    /** 判断是否为只读 HTTP 方法。 */
    private static boolean isReadMethod(String method) {
        return METHOD_GET.equalsIgnoreCase(method) || METHOD_HEAD.equalsIgnoreCase(method)
                || METHOD_OPTIONS.equalsIgnoreCase(method);
    }

    /** 按配置维度拼接采样 key。 */
    private String buildKey(String path, String matchedPrefix, String clientIp, String deviceId) {
        GatewayProperties.AccessLogRateLimitKeyStrategy strategy = gatewayProperties
                .getAccessLogRateLimitKeyStrategy();
        if (strategy == null) {
            strategy = GatewayProperties.AccessLogRateLimitKeyStrategy.PATH;
        }
        StringBuilder key = new StringBuilder(matchedPrefix != null ? matchedPrefix : path);
        key.append('|');
        switch (strategy) {
            case IP_PATH:
                key.append(clientIp).append('|').append(path);
                break;
            case DEVICE_PATH:
                key.append(deviceId).append('|').append(path);
                break;
            case IP:
                key.append(clientIp);
                break;
            case DEVICE_ID:
                key.append(deviceId);
                break;
            case PATH:
            default:
                key.append(path);
                break;
        }
        return key.toString();
    }

    /** 在间隔内已记录过则返回 {@code false}，否则写入当前时间并返回 {@code true}。 */
    private boolean tryAcquire(String key, long intervalMs) {
        long now = System.currentTimeMillis();
        Long last = lastRecordTime.get(key);
        if (last != null && now - last < intervalMs) {
            return false;
        }
        lastRecordTime.put(key, now);
        pruneIfNeeded(now);
        return true;
    }

    /** 容量超限时清理过期 key。 */
    private void pruneIfNeeded(long now) {
        if (lastRecordTime.size() <= MAX_TRACKED_KEYS) {
            return;
        }
        lastRecordTime.entrySet().removeIf(entry -> now - entry.getValue() > STALE_MILLIS);
    }

}
