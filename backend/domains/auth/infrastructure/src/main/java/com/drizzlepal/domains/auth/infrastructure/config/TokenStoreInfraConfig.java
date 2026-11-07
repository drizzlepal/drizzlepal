package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 令牌存储配置。 */
public class TokenStoreInfraConfig implements InfrastructureConfig {

    /**
     * 令牌存储提供商（DB/Redis）
     */
    private ProviderInfraConfig provider = ProviderInfraConfig.DB;

    /**
     * 会话键 Redis key 前缀
     */
    private String sessionKeyPrefix = "auth:session:";

    /**
     * 用户会话集合 Redis key 前缀
     */
    private String userSessionSetPrefix = "auth:session:user:";

    /**
     * 刷新令牌键 Redis key 前缀
     */
    private String refreshTokenKeyPrefix = "auth:refresh-token:";

    /**
     * 刷新令牌哈希键 Redis key 前缀
     */
    private String refreshTokenHashPrefix = "auth:refresh-token:hash:";

    /**
     * 刷新令牌会话集合 Redis key 前缀
     */
    private String refreshTokenSessionSetPrefix = "auth:refresh-token:session:";

    public ProviderInfraConfig getProvider() {
        return provider;
    }

    public void setProvider(ProviderInfraConfig provider) {
        this.provider = provider;
    }

    public String getSessionKeyPrefix() {
        return sessionKeyPrefix;
    }

    public void setSessionKeyPrefix(String sessionKeyPrefix) {
        this.sessionKeyPrefix = sessionKeyPrefix;
    }

    public String getUserSessionSetPrefix() {
        return userSessionSetPrefix;
    }

    public void setUserSessionSetPrefix(String userSessionSetPrefix) {
        this.userSessionSetPrefix = userSessionSetPrefix;
    }

    public String getRefreshTokenKeyPrefix() {
        return refreshTokenKeyPrefix;
    }

    public void setRefreshTokenKeyPrefix(String refreshTokenKeyPrefix) {
        this.refreshTokenKeyPrefix = refreshTokenKeyPrefix;
    }

    public String getRefreshTokenHashPrefix() {
        return refreshTokenHashPrefix;
    }

    public void setRefreshTokenHashPrefix(String refreshTokenHashPrefix) {
        this.refreshTokenHashPrefix = refreshTokenHashPrefix;
    }

    public String getRefreshTokenSessionSetPrefix() {
        return refreshTokenSessionSetPrefix;
    }

    public void setRefreshTokenSessionSetPrefix(String refreshTokenSessionSetPrefix) {
        this.refreshTokenSessionSetPrefix = refreshTokenSessionSetPrefix;
    }
}
