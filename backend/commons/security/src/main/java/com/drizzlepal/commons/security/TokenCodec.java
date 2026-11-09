package com.drizzlepal.commons.security;

/**
 * 访问令牌编解码端口：签发与解析 JWT 访问令牌，供各域共享使用。
 */
public interface TokenCodec {

    /**
     * 签发访问令牌。
     *
     * @param token 访问令牌载荷
     * @return 已签名的 JWT 令牌字符串
     */
    String issue(AccessToken token);

    /**
     * 解析并验证访问令牌。
     *
     * @param token JWT 令牌字符串
     * @return 访问令牌载荷
     */
    AccessToken decode(String token);

}
