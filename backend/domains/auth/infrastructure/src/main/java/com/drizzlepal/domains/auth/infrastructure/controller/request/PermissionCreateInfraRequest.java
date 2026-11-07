package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "创建权限请求")
public class PermissionCreateInfraRequest implements InfrastructureRequest {

    /** 权限编码。 */
    @NotBlank(message = "权限编码不能为空")
    @Schema(description = "权限编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /** 权限名称。 */
    @NotBlank(message = "权限名称不能为空")
    @Schema(description = "权限名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 资源编码集合。 */
    @Schema(description = "资源编码集合")
    private Set<String> resourceIds;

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
