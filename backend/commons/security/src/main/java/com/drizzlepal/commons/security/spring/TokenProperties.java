package com.drizzlepal.commons.security.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 公共安全配置：访问令牌签发与解析密钥。
 */
@ConfigurationProperties(prefix = "drizzlepal.security")
public class TokenProperties {

    /**
     * 访问令牌签发与解析密钥。
     */
    private String tokenSecret = "change-me-auth-access-token-secret";

    public String getTokenSecret() {
        return tokenSecret;
    }

    public void setTokenSecret(String tokenSecret) {
        this.tokenSecret = tokenSecret;
    }

}
