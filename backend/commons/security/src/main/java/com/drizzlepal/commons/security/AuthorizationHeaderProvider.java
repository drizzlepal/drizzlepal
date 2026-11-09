package com.drizzlepal.commons.security;

public interface AuthorizationHeaderProvider {

    /**
     * 获取当前请求的授权头字符串。
     *
     * @return 授权头字符串
     */
    String getAuthorizationHeader();

}
