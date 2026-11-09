package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 认证配置属性。 */
@Component
@ConfigurationProperties(prefix = "drizzlepal.auth")
public class AuthPropertiesInfraConfig implements InfrastructureConfig {

    /**
     * 令牌 TTL 配置（访问令牌/刷新令牌/会话有效期）
     */
    private final TokenInfraConfig token = new TokenInfraConfig();

    /**
     * 令牌存储配置（存储提供商与 Redis key 前缀）
     */
    private final TokenStoreInfraConfig tokenStore = new TokenStoreInfraConfig();

    /** 获取令牌 TTL 配置（访问令牌/刷新令牌/会话有效期）。 */
    public TokenInfraConfig getToken() {
        return token;
    }

    /** 获取令牌存储配置（存储提供商与 Redis key 前缀）。 */
    public TokenStoreInfraConfig getTokenStore() {
        return tokenStore;
    }
}
