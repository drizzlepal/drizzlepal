package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "创建角色请求")
public class RoleCreateInfraRequest implements InfrastructureRequest {

    /** 角色编码。 */
    @NotBlank(message = "角色编码不能为空")
    @Schema(description = "角色编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /** 角色名称。 */
    @NotBlank(message = "角色名称不能为空")
    @Schema(description = "角色名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 权限编码集合。 */
    @Schema(description = "权限编码集合")
    private Set<String> permissionIds;

    /** 获取角色编码。 */
    public String getId() {
        return id;
    }

    /** 设置角色编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取角色名称。 */
    public String getName() {
        return name;
    }

    /** 设置角色名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取权限编码集合。 */
    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    /** 设置权限编码集合。 */
    public void setPermissionIds(Set<String> permissionIds) {
        this.permissionIds = permissionIds;
    }

}
