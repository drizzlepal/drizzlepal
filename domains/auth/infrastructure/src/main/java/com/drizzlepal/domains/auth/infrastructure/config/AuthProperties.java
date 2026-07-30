package com.drizzlepal.domains.auth.infrastructure.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "drizzlepal.auth")
public class AuthProperties {

    private final Token token = new Token();

    private final TokenStore tokenStore = new TokenStore();

    public Token getToken() {
        return token;
    }

    public TokenStore getTokenStore() {
        return tokenStore;
    }

    public static class Token {

        private String accessTokenSecret = "change-me-auth-access-token-secret";

        private Duration accessTokenTtl = Duration.ofMinutes(15);

        private Duration refreshTokenTtl = Duration.ofDays(30);

        private Duration sessionTtl = Duration.ofDays(30);

        public String getAccessTokenSecret() {
            return accessTokenSecret;
        }

        public void setAccessTokenSecret(String accessTokenSecret) {
            this.accessTokenSecret = accessTokenSecret;
        }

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

    public static class TokenStore {

        private Provider provider = Provider.DB;

        private String sessionKeyPrefix = "auth:session:";

        private String userSessionSetPrefix = "auth:session:user:";

        private String refreshTokenKeyPrefix = "auth:refresh-token:";

        private String refreshTokenHashPrefix = "auth:refresh-token:hash:";

        private String refreshTokenSessionSetPrefix = "auth:refresh-token:session:";

        public Provider getProvider() {
            return provider;
        }

        public void setProvider(Provider provider) {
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

        public enum Provider {

            DB,

            REDIS
        }
    }
}
