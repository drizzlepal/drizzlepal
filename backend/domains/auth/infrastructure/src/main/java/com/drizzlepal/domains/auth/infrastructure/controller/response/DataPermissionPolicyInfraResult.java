package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "数据权限策略响应")
public class DataPermissionPolicyInfraResult implements InfrastructureResponse {

    /** 策略编码。 */
    @Schema(description = "策略编码")
    private String id;

    /** 角色ID。 */
    @Schema(description = "角色ID")
    private String roleId;

    /** 资源ID。 */
    @Schema(description = "资源ID")
    private String resourceId;

    /** 策略类型。 */
    @Schema(description = "策略类型")
    private String scopeType;

    /** 白/黑名单 ID 集合。 */
    @Schema(description = "白/黑名单 ID 集合")
    private List<String> scopeValues;

    /** 创建人。 */
    @Schema(description = "创建人")
    private String createdBy;

    /** 更新人。 */
    @Schema(description = "更新人")
    private String updatedBy;

    /** 创建时间。 */
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    /** 构造DataPermissionPolicyInfraResult。 */
    public DataPermissionPolicyInfraResult() {}

    /**
     * 构造 数据权限策略响应。
     *
     * @param id
     *        策略编码
     * @param roleId
     *        角色ID
     * @param resourceId
     *        资源ID
     * @param scopeType
     *        策略类型
     * @param scopeValues
     *        白/黑名单 ID 集合
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     */
    public DataPermissionPolicyInfraResult(String id, String roleId, String resourceId, String scopeType,
            List<String> scopeValues, String createdBy, String updatedBy, LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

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

    /** 获取策略类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 设置策略类型。 */
    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    /** 获取白/黑名单 ID 集合。 */
    public List<String> getScopeValues() {
        return scopeValues;
    }

    /** 设置白/黑名单 ID 集合。 */
    public void setScopeValues(List<String> scopeValues) {
        this.scopeValues = scopeValues;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 设置创建人。 */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 设置更新人。 */
    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

}
