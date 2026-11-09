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

    /** 获取令牌存储提供商（DB/Redis）。 */
    public ProviderInfraConfig getProvider() {
        return provider;
    }

    /** 设置令牌存储提供商（DB/Redis）。 */
    public void setProvider(ProviderInfraConfig provider) {
        this.provider = provider;
    }

    /** 获取会话键 Redis key 前缀。 */
    public String getSessionKeyPrefix() {
        return sessionKeyPrefix;
    }

    /** 设置会话键 Redis key 前缀。 */
    public void setSessionKeyPrefix(String sessionKeyPrefix) {
        this.sessionKeyPrefix = sessionKeyPrefix;
    }

    /** 获取用户会话集合 Redis key 前缀。 */
    public String getUserSessionSetPrefix() {
        return userSessionSetPrefix;
    }

    /** 设置用户会话集合 Redis key 前缀。 */
    public void setUserSessionSetPrefix(String userSessionSetPrefix) {
        this.userSessionSetPrefix = userSessionSetPrefix;
    }

    /** 获取刷新令牌键 Redis key 前缀。 */
    public String getRefreshTokenKeyPrefix() {
        return refreshTokenKeyPrefix;
    }

    /** 设置刷新令牌键 Redis key 前缀。 */
    public void setRefreshTokenKeyPrefix(String refreshTokenKeyPrefix) {
        this.refreshTokenKeyPrefix = refreshTokenKeyPrefix;
    }

    /** 获取刷新令牌哈希键 Redis key 前缀。 */
    public String getRefreshTokenHashPrefix() {
        return refreshTokenHashPrefix;
    }

    /** 设置刷新令牌哈希键 Redis key 前缀。 */
    public void setRefreshTokenHashPrefix(String refreshTokenHashPrefix) {
        this.refreshTokenHashPrefix = refreshTokenHashPrefix;
    }

    /** 获取刷新令牌会话集合 Redis key 前缀。 */
    public String getRefreshTokenSessionSetPrefix() {
        return refreshTokenSessionSetPrefix;
    }

    /** 设置刷新令牌会话集合 Redis key 前缀。 */
    public void setRefreshTokenSessionSetPrefix(String refreshTokenSessionSetPrefix) {
        this.refreshTokenSessionSetPrefix = refreshTokenSessionSetPrefix;
    }
}
