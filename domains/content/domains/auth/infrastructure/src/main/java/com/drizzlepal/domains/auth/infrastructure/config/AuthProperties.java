package com.drizzlepal.domains.auth.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 认证配置属性。 */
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
}
