package com.drizzlepal.domains.auth.api.result;

import com.drizzlepal.domains.common.api.result.AbstractApiResult;

import java.util.Set;

public class ApiAuthenticationInfoResult extends AbstractApiResult {

    private static final long serialVersionUID = 1L;

    private final String userId;

    private final String username;

    private final String sessionId;

    private final Set<String> roleIds;

    private final Set<String> permissionIds;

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
    public ApiAuthenticationInfoResult(String userId, String username, String sessionId, Set<String> roleIds,
            Set<String> permissionIds, Set<String> resourceIds) {
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.roleIds = roleIds;
        this.permissionIds = permissionIds;
        this.resourceIds = resourceIds;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getSessionId() {
        return sessionId;
    }

    public Set<String> getRoleIds() {
        return roleIds;
    }

    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    public Set<String> getResourceIds() {
        return resourceIds;
    }

}
