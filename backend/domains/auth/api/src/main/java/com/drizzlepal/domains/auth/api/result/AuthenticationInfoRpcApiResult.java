package com.drizzlepal.domains.auth.api.result;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

import java.util.Set;

public class AuthenticationInfoRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 用户 ID，标识当前登录用户。
     */
    private final String userId;

    /**
     * 用户名，用于展示与识别。
     */
    private final String username;

    /**
     * 会话 ID，标识当前认证会话。
     */
    private final String sessionId;

    /**
     * 用户拥有的角色 ID 集合。
     */
    private final Set<String> roleIds;

    /**
     * 用户拥有的权限 ID 集合。
     */
    private final Set<String> permissionIds;

    /**
     * 用户可访问的资源 ID 集合。
     */
    private final Set<String> resourceIds;

    /**
     * 构造认证信息结果。
     *
     * @param userId
     *        用户ID
     * @param username
     *        用户名
     * @param sessionId
     *        会话ID
     * @param roleIds
     *        角色ID集合
     * @param permissionIds
     *        权限ID集合
     * @param resourceIds
     *        资源ID集合
     */
    public AuthenticationInfoRpcApiResult(String userId, String username, String sessionId, Set<String> roleIds,
            Set<String> permissionIds, Set<String> resourceIds) {
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.roleIds = roleIds;
        this.permissionIds = permissionIds;
        this.resourceIds = resourceIds;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取会话 ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取角色 ID 集合。 */
    public Set<String> getRoleIds() {
        return roleIds;
    }

    /** 获取权限 ID 集合。 */
    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    /** 获取资源 ID 集合。 */
    public Set<String> getResourceIds() {
        return resourceIds;
    }

}
