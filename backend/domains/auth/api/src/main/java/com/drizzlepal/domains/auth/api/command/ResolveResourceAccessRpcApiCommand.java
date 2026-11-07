package com.drizzlepal.domains.auth.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class ResolveResourceAccessRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 用户 ID，用于确定访问主体。
     */
    private final String userId;

    /**
     * 资源 ID，用于确定访问目标资源。
     */
    private final String resourceId;

    public ResolveResourceAccessRpcApiCommand(String userId, String resourceId) {
        this.userId = userId;
        this.resourceId = resourceId;
    }

    public String getUserId() {
        return userId;
    }

    public String getResourceId() {
        return resourceId;
    }

}
