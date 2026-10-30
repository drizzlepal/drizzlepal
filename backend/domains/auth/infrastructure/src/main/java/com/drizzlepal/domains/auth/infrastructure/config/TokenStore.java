package com.drizzlepal.domains.auth.infrastructure.config;

/** 令牌存储配置。 */
public class TokenStore {

    private ProviderDomainAggregate provider = ProviderDomainAggregate.DB;

    private String sessionKeyPrefix = "auth:session:";

    private String userSessionSetPrefix = "auth:session:user:";

    private String refreshTokenKeyPrefix = "auth:refresh-token:";

    private String refreshTokenHashPrefix = "auth:refresh-token:hash:";

    private String refreshTokenSessionSetPrefix = "auth:refresh-token:session:";

    public ProviderDomainAggregate getProvider() {
        return provider;
    }

    public void setProvider(ProviderDomainAggregate provider) {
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
