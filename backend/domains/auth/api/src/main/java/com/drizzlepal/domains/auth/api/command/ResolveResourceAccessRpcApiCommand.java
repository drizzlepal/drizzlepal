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

    /**
     * 构造资源访问解析命令。
     *
     * @param userId     用户 ID
     * @param resourceId 资源 ID
     */
    public ResolveResourceAccessRpcApiCommand(String userId, String resourceId) {
        this.userId = userId;
        this.resourceId = resourceId;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取资源 ID。 */
    public String getResourceId() {
        return resourceId;
    }

}
