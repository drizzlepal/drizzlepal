package com.drizzlepal.domains.auth.infrastructure.controller.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

@Schema(description = "用户认证信息响应")
public class AuthInfoInfraResult implements InfrastructureResponse {

    @Schema(description = "用户 ID")
    private String userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "会话 ID")
    private String sessionId;

    @Schema(description = "角色 ID 集合")
    private List<String> roleIds;

    @Schema(description = "权限 ID 集合")
    private List<String> permissionIds;

    @Schema(description = "资源 ID 集合（menu.*/button.*/api.* 等动作级资源码）")
    private List<String> resourceIds;

    public AuthInfoInfraResult() {}

    /**
     * 构造 用户认证信息响应。
     *
     * @param userId
     *        用户 ID
     * @param username
     *        用户名
     * @param sessionId
     *        会话 ID
     * @param roleIds
     *        角色 ID 集合
     * @param permissionIds
     *        权限 ID 集合
     * @param resourceIds
     *        资源 ID 集合
     */
    public AuthInfoInfraResult(String userId, String username, String sessionId, List<String> roleIds,
            List<String> permissionIds, List<String> resourceIds) {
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

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public List<String> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<String> roleIds) {
        this.roleIds = roleIds;
    }

    public List<String> getPermissionIds() {
        return permissionIds;
    }

    public void setPermissionIds(List<String> permissionIds) {
        this.permissionIds = permissionIds;
    }

    public List<String> getResourceIds() {
        return resourceIds;
    }

    public void setResourceIds(List<String> resourceIds) {
        this.resourceIds = resourceIds;
    }

}