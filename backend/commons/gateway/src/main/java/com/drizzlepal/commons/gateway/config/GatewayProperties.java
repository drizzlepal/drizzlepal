package com.drizzlepal.commons.gateway.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 网关横切能力配置项（前缀 {@code drizzlepal.gateway}）。
 *
 * <p>
 * 接口日志无需 Redis，默认开启；流量统计与限流依赖 Redis，默认关闭，显式开启且上下文存在 {@code StringRedisTemplate}
 * 时才注册对应 Bean。
 * </p>
 */
@ConfigurationProperties(prefix = "drizzlepal.gateway")
public class GatewayProperties {

    /** 总开关：关闭后整个网关 Filter 链不再注册。 */
    private boolean enabled = true;

    /** 接口日志（AccessLog）开关。 */
    private boolean accessLog = true;

    /** 接口日志限流配置：{pathPrefix=intervalMs}，如 "/api/contents=5000" 表示 5 秒内同一路径只记录一次。 */
    private Map<String, Long> accessLogRateLimit = new HashMap<>();

    /** 接口日志限流维度。 */
    private AccessLogRateLimitKeyStrategy accessLogRateLimitKeyStrategy = AccessLogRateLimitKeyStrategy.PATH;

    /**
     * 只读请求（GET/HEAD/OPTIONS）未命中 {@link #accessLogRateLimit} 前缀时的默认采样间隔（毫秒）。
     * 默认 5000，即同一路径 5 秒内只记录一条访问日志；设为 0 或负数关闭只读采样。
     */
    private long accessLogReadOnlyIntervalMs = 5000L;

    /** 不记录访问日志的路径前缀（actuator、swagger、docs 等），支持运行时刷新。 */
    private String[] accessLogExcludePaths = {"/actuator", "/swagger-ui", "/v3/api-docs", "/docs",
            "/drizzlepal/apidoc"};

    /** 流量统计开关（依赖 Redis）。 */
    private boolean statistics = false;

    /** 限流配置。 */
    private RateLimit rateLimit = new RateLimit();

    /** 是否启用总开关。 */
    public boolean isEnabled() {
        return enabled;
    }

    /** 设置总开关。 */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** 是否启用接口日志。 */
    public boolean isAccessLog() {
        return accessLog;
    }

    /** 设置接口日志开关。 */
    public void setAccessLog(boolean accessLog) {
        this.accessLog = accessLog;
    }

    /** 获取接口日志限流配置。 */
    public Map<String, Long> getAccessLogRateLimit() {
        return accessLogRateLimit;
    }

    /** 设置接口日志限流配置。 */
    public void setAccessLogRateLimit(Map<String, Long> accessLogRateLimit) {
        this.accessLogRateLimit = accessLogRateLimit != null ? accessLogRateLimit : new HashMap<>();
    }

    /** 获取接口日志限流维度。 */
    public AccessLogRateLimitKeyStrategy getAccessLogRateLimitKeyStrategy() {
        return accessLogRateLimitKeyStrategy;
    }

    /** 设置接口日志限流维度。 */
    public void setAccessLogRateLimitKeyStrategy(AccessLogRateLimitKeyStrategy accessLogRateLimitKeyStrategy) {
        this.accessLogRateLimitKeyStrategy = accessLogRateLimitKeyStrategy;
    }

    /** 获取只读请求的默认采样间隔（毫秒）。 */
    public long getAccessLogReadOnlyIntervalMs() {
        return accessLogReadOnlyIntervalMs;
    }

    /** 设置只读请求的默认采样间隔（毫秒）。 */
    public void setAccessLogReadOnlyIntervalMs(long accessLogReadOnlyIntervalMs) {
        this.accessLogReadOnlyIntervalMs = accessLogReadOnlyIntervalMs;
    }

    /** 获取不记录访问日志的路径前缀。 */
    public String[] getAccessLogExcludePaths() {
        return accessLogExcludePaths;
    }

    /** 设置不记录访问日志的路径前缀。 */
    public void setAccessLogExcludePaths(String[] accessLogExcludePaths) {
        this.accessLogExcludePaths = accessLogExcludePaths != null ? accessLogExcludePaths : new String[0];
    }

    /** 是否启用流量统计。 */
    public boolean isStatistics() {
        return statistics;
    }

    /** 设置流量统计开关。 */
    public void setStatistics(boolean statistics) {
        this.statistics = statistics;
    }

    /** 获取限流配置。 */
    public RateLimit getRateLimit() {
        return rateLimit;
    }

    /** 设置限流配置。 */
    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    /** 接口日志限流配置子项。 */
    public static class AccessLogRateLimitConfig {
        /** 限流维度。 */
        private AccessLogRateLimitKeyStrategy keyStrategy = AccessLogRateLimitKeyStrategy.PATH;

        /** 路径前缀与间隔毫秒映射，如 "/api/contents=5000"。 */
        private Map<String, Long> rateLimit = new HashMap<>();

        /** 获取限流维度。 */
        public AccessLogRateLimitKeyStrategy getKeyStrategy() {
            return keyStrategy;
        }

        /** 设置限流维度。 */
        public void setKeyStrategy(AccessLogRateLimitKeyStrategy keyStrategy) {
            this.keyStrategy = keyStrategy;
        }

        /** 获取路径前缀与间隔毫秒映射。 */
        public Map<String, Long> getRateLimit() {
            return rateLimit;
        }

        /** 设置路径前缀与间隔毫秒映射。 */
        public void setRateLimit(Map<String, Long> rateLimit) {
            this.rateLimit = rateLimit != null ? rateLimit : new HashMap<>();
        }
    }

    /** 限流配置子项。 */
    public static class RateLimit {

        /** 限流开关（依赖 Redis）。 */
        private boolean enabled = false;

        /** 滑动窗口内允许的最大请求数。 */
        private long limit = 100;

        /** 滑动窗口长度（秒）。 */
        private long windowSeconds = 60;

        /** 限流维度。 */
        private KeyStrategy keyStrategy = KeyStrategy.IP_PATH;

        /** 放行的路径前缀（如 {@code /swagger-ui}、{@code /v3/api-docs}）。 */
        private String[] excludePaths = {};

        /** 是否启用限流。 */
        public boolean isEnabled() {
            return enabled;
        }

        /** 设置限流开关。 */
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        /** 获取滑动窗口内允许的最大请求数。 */
        public long getLimit() {
            return limit;
        }

        /** 设置滑动窗口内允许的最大请求数。 */
        public void setLimit(long limit) {
            this.limit = limit;
        }

        /** 获取滑动窗口长度（秒）。 */
        public long getWindowSeconds() {
            return windowSeconds;
        }

        /** 设置滑动窗口长度（秒）。 */
        public void setWindowSeconds(long windowSeconds) {
            this.windowSeconds = windowSeconds;
        }

        /** 获取限流维度。 */
        public KeyStrategy getKeyStrategy() {
            return keyStrategy;
        }

        /** 设置限流维度。 */
        public void setKeyStrategy(KeyStrategy keyStrategy) {
            this.keyStrategy = keyStrategy;
        }

        /** 获取放行的路径前缀。 */
        public String[] getExcludePaths() {
            return excludePaths;
        }

        /** 设置放行的路径前缀。 */
        public void setExcludePaths(String[] excludePaths) {
            this.excludePaths = excludePaths;
        }

    }

    /** 限流 key 的构建维度（网关限流）。 */
    public enum KeyStrategy {
        /** 仅按客户端 IP 限流。 */
        IP,
        /** 按客户端 IP + 请求路径限流。 */
        IP_PATH
    }

    /** 接口日志限流 key 的构建维度。 */
    public enum AccessLogRateLimitKeyStrategy {
        /** 仅按请求路径限流。 */
        PATH,
        /** 按客户端 IP + 请求路径限流。 */
        IP_PATH,
        /** 按设备 ID + 请求路径限流。 */
        DEVICE_PATH,
        /** 仅按客户端 IP 限流。 */
        IP,
        /** 仅按设备 ID 限流。 */
        DEVICE_ID
    }

}
