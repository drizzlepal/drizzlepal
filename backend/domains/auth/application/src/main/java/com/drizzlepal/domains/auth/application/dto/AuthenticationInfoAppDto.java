package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class AuthenticationInfoAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String userId;

    /**
     * 用户名
     */
    private final String username;

    /**
     * 会话ID
     */
    private final String sessionId;

    /**
     * 角色ID集合
     */
    private final Set<String> roleIds;

    /**
     * 权限ID集合
     */
    private final Set<String> permissionIds;

    /**
     * 资源ID集合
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
    public AuthenticationInfoAppDto(String userId, String username, String sessionId, Set<String> roleIds,
            Set<String> permissionIds, Set<String> resourceIds) {
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.roleIds = roleIds;
        this.permissionIds = permissionIds;
        this.resourceIds = resourceIds;
    }

    /** 获取用户ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取会话ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取角色ID集合。 */
    public Set<String> getRoleIds() {
        return roleIds;
    }

    /** 获取权限ID集合。 */
    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    /** 获取资源ID集合。 */
    public Set<String> getResourceIds() {
        return resourceIds;
    }

}
