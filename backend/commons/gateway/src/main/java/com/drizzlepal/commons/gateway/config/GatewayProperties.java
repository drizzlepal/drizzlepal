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

    /** 限流 key 的构建维度。 */
    public enum KeyStrategy {
        /** 仅按客户端 IP 限流。 */
        IP,
        /** 按客户端 IP + 请求路径限流。 */
        IP_PATH
    }

}
