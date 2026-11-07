package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import java.time.Duration;

/** 认证令牌 TTL 配置。 */
public class TokenInfraConfig implements InfrastructureConfig {

    /**
     * 访问令牌有效期
     */
    private Duration accessTokenTtl = Duration.ofMinutes(15);

    /**
     * 刷新令牌有效期
     */
    private Duration refreshTokenTtl = Duration.ofDays(30);

    /**
     * 会话有效期
     */
    private Duration sessionTtl = Duration.ofDays(30);

    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    public void setAccessTokenTtl(Duration accessTokenTtl) {
        this.accessTokenTtl = accessTokenTtl;
    }

    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    public void setRefreshTokenTtl(Duration refreshTokenTtl) {
        this.refreshTokenTtl = refreshTokenTtl;
    }

    public Duration getSessionTtl() {
        return sessionTtl;
    }

    public void setSessionTtl(Duration sessionTtl) {
        this.sessionTtl = sessionTtl;
    }
}
