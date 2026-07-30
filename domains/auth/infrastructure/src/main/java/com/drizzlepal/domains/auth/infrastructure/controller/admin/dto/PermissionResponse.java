package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "权限响应")
public class PermissionResponse {

    @Schema(description = "权限编码")
    private String id;

    @Schema(description = "权限名称")
    private String name;

    @Schema(description = "资源编码集合")
    private Set<String> resourceIds;

    public PermissionResponse() {}

    public PermissionResponse(String id, String name, Set<String> resourceIds) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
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

    public Set<String> getResourceIds() {
        return resourceIds;
    }

    public void setResourceIds(Set<String> resourceIds) {
        this.resourceIds = resourceIds;
    }

}
