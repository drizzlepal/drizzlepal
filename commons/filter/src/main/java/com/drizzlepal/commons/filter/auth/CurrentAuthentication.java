package com.drizzlepal.commons.filter.auth;

import java.util.Set;

/**
 * 当前认证信息：表示当前请求/调用链上已认证主体的会话、身份与权限集合，供各领域按需读取。
 */
public class CurrentAuthentication {

    private final String userId;

    private final String username;

    private final String sessionId;

    private final Set<String> roleIds;

    private final Set<String> permissionIds;

    private final Set<String> resourceIds;

    public CurrentAuthentication(String userId, String username, String sessionId, Set<String> roleIds,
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
