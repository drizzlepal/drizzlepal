package com.drizzlepal.domains.auth.infrastructure.config;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 认证配置属性。 */
@Component
@ConfigurationProperties(prefix = "drizzlepal.auth")
public  class AuthPropertiesInfraConfig implements InfrastructureConfig {

    private final TokenInfraConfig token = new TokenInfraConfig();

    private final TokenStoreInfraConfig tokenStore = new TokenStoreInfraConfig();

    public TokenInfraConfig getToken() {
        return token;
    }

    public TokenStoreInfraConfig getTokenStore() {
        return tokenStore;
    }
}
