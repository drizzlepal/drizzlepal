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

    /** 获取访问令牌有效期。 */
    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    /** 设置访问令牌有效期。 */
    public void setAccessTokenTtl(Duration accessTokenTtl) {
        this.accessTokenTtl = accessTokenTtl;
    }

    /** 获取刷新令牌有效期。 */
    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    /** 设置刷新令牌有效期。 */
    public void setRefreshTokenTtl(Duration refreshTokenTtl) {
        this.refreshTokenTtl = refreshTokenTtl;
    }

    /** 获取会话有效期。 */
    public Duration getSessionTtl() {
        return sessionTtl;
    }

    /** 设置会话有效期。 */
    public void setSessionTtl(Duration sessionTtl) {
        this.sessionTtl = sessionTtl;
    }
}
