package com.drizzlepal.commons.security;

/**
 * 访问令牌编解码端口：签发与解析 JWT 访问令牌，供各域共享使用。
 */
public interface TokenCodec {

    String issue(AccessToken token);

    AccessToken decode(String token);

}
