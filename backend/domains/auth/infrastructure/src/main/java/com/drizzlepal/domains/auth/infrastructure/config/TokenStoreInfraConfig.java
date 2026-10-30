package com.drizzlepal.domains.auth.infrastructure.config;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 令牌存储配置。 */
public  class TokenStoreInfraConfig implements InfrastructureConfig {

    private ProviderInfraConfig provider = ProviderInfraConfig.DB;

    private String sessionKeyPrefix = "auth:session:";

    private String userSessionSetPrefix = "auth:session:user:";

    private String refreshTokenKeyPrefix = "auth:refresh-token:";

    private String refreshTokenHashPrefix = "auth:refresh-token:hash:";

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
