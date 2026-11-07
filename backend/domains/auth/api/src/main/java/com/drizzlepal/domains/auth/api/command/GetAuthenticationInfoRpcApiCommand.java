package com.drizzlepal.domains.auth.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class GetAuthenticationInfoRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 访问令牌，用于身份认证与会话维持。
     */
    private final String accessToken;

    public GetAuthenticationInfoRpcApiCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
