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

    /**
     * 获取访问令牌签发与解析密钥。
     *
     * @return 令牌密钥
     */
    public String getTokenSecret() {
        return tokenSecret;
    }

    /**
     * 设置访问令牌签发与解析密钥。
     *
     * @param tokenSecret 令牌密钥
     */
    public void setTokenSecret(String tokenSecret) {
        this.tokenSecret = tokenSecret;
    }

}
