package com.drizzlepal.domains.auth.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class GetAuthenticationInfoRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 访问令牌，用于身份认证与会话维持。
     */
    private final String accessToken;

    /**
     * 构造获取认证信息命令。
     *
     * @param accessToken 访问令牌
     */
    public GetAuthenticationInfoRpcApiCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    /** 获取访问令牌。 */
    public String getAccessToken() {
        return accessToken;
    }

}
