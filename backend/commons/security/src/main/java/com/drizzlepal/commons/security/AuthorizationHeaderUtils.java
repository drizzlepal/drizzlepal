package com.drizzlepal.commons.security;

public final class AuthorizationHeaderUtils {

    /** HTTP Authorization 请求头名称。 */
    public static final String HTTP_HEADER = "Authorization";

    /**
     * HTTP Authorization 头 Bearer 前缀字符串。
     */
    private static final String BEARER_PREFIX = "Bearer ";

    private AuthorizationHeaderUtils() {}

    /**
     * 从 Authorization 头中提取 Bearer 令牌。
     *
     * @param authorization
     *        Authorization 头的值，可能为 null
     * @return 令牌字符串；若为空或格式不正确则返回 null
     */
    public static String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

}
