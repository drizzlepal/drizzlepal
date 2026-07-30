package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "角色响应")
public class RoleResponse {

    @Schema(description = "角色编码")
    private String id;

    @Schema(description = "角色名称")
    private String name;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "权限编码集合")
    private Set<String> permissionIds;

    public RoleResponse() {}

    public RoleResponse(String id, String name, String status, Set<String> permissionIds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    public void setPermissionIds(Set<String> permissionIds) {
        this.permissionIds = permissionIds;
    }

}
