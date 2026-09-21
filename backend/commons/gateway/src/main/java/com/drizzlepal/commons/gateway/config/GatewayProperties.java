package com.drizzlepal.commons.gateway.config;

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

    /** 流量统计开关（依赖 Redis）。 */
    private boolean statistics = false;

    /** 限流配置。 */
    private RateLimit rateLimit = new RateLimit();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAccessLog() {
        return accessLog;
    }

    public void setAccessLog(boolean accessLog) {
        this.accessLog = accessLog;
    }

    public boolean isStatistics() {
        return statistics;
    }

    public void setStatistics(boolean statistics) {
        this.statistics = statistics;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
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

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public long getLimit() {
            return limit;
        }

        public void setLimit(long limit) {
            this.limit = limit;
        }

        public long getWindowSeconds() {
            return windowSeconds;
        }

        public void setWindowSeconds(long windowSeconds) {
            this.windowSeconds = windowSeconds;
        }

        public KeyStrategy getKeyStrategy() {
            return keyStrategy;
        }

        public void setKeyStrategy(KeyStrategy keyStrategy) {
            this.keyStrategy = keyStrategy;
        }

        public String[] getExcludePaths() {
            return excludePaths;
        }

        public void setExcludePaths(String[] excludePaths) {
            this.excludePaths = excludePaths;
        }

    }

    /** 限流 key 的构建维度。 */
    public enum KeyStrategy {
        /** 仅按客户端 IP 限流。 */
        IP,
        /** 按客户端 IP + 请求路径限流。 */
        IP_PATH
    }

}
