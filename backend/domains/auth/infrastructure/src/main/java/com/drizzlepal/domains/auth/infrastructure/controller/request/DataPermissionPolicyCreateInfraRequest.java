package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "创建数据权限策略请求")
public class DataPermissionPolicyCreateInfraRequest implements InfrastructureRequest {

    /** 策略编码。 */
    @NotBlank(message = "策略编码不能为空")
    @Schema(description = "策略编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /** 角色ID。 */
    @NotBlank(message = "角色ID不能为空")
    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String roleId;

    /** 资源ID。 */
    @NotBlank(message = "资源ID不能为空")
    @Schema(description = "资源ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String resourceId;

    /** 策略类型。 */
    @NotBlank(message = "策略类型不能为空")
    @Schema(description = "策略类型：ALL/SELF/TAG_CATEGORY_ID_WHITELIST/"
            + "TAG_CATEGORY_ID_BLACKLIST/TAG_ID_WHITELIST/TAG_ID_BLACKLIST",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String scopeType;

    /** 白/黑名单 ID 集合（ALL/SELF 可不填）。 */
    @Schema(description = "白/黑名单 ID 集合（ALL/SELF 可不填）")
    private List<String> scopeValues;

    /** 获取策略编码。 */
    public String getId() {
        return id;
    }

    /** 设置策略编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取角色ID。 */
    public String getRoleId() {
        return roleId;
    }

    /** 设置角色ID。 */
    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }

    /** 获取资源ID。 */
    public String getResourceId() {
        return resourceId;
    }

    /** 设置资源ID。 */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    /** 获取范围类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 设置范围类型。 */
    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    /** 获取白/黑名单 ID 集合（ALL/SELF 可不填）。 */
    public List<String> getScopeValues() {
        return scopeValues;
    }

    /** 设置白/黑名单 ID 集合（ALL/SELF 可不填）。 */
    public void setScopeValues(List<String> scopeValues) {
        this.scopeValues = scopeValues;
    }

}
