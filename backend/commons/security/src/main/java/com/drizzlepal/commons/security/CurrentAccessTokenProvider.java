package com.drizzlepal.commons.security;

public interface CurrentAccessTokenProvider {

    /**
     * 从当前请求授权头中提取 Bearer 令牌字符串。
     *
     * @return Bearer 令牌字符串
     */
    default String getAccessToken() {
        return AuthorizationHeaderUtils.extractBearerToken(currentAuthorizationHeader());
    }

    /**
     * 获取当前请求的授权头字符串。
     *
     * @return 授权头字符串
     */
    String currentAuthorizationHeader();

}
