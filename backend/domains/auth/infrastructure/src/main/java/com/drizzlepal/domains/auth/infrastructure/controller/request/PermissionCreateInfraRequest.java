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

    /** 获取权限编码。 */
    public String getId() {
        return id;
    }

    /** 设置权限编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取权限名称。 */
    public String getName() {
        return name;
    }

    /** 设置权限名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取资源编码集合。 */
    public Set<String> getResourceIds() {
        return resourceIds;
    }

    /** 设置资源编码集合。 */
    public void setResourceIds(Set<String> resourceIds) {
        this.resourceIds = resourceIds;
    }

}
