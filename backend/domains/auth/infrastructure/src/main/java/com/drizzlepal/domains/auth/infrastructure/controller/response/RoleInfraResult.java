package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.Set;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "角色响应")
public class RoleInfraResult implements InfrastructureResponse {

    /** 角色编码。 */
    @Schema(description = "角色编码")
    private String id;

    /** 角色名称。 */
    @Schema(description = "角色名称")
    private String name;

    /** 状态。 */
    @Schema(description = "状态")
    private String status;

    /** 权限编码集合。 */
    @Schema(description = "权限编码集合")
    private Set<String> permissionIds;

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

    /** 是否系统内置。 */
    @Schema(description = "是否系统内置")
    private boolean builtIn;

    /** 构造RoleInfraResult。 */
    public RoleInfraResult() {}

    /**
     * 构造 角色响应。
     *
     * @param id
     *        角色编码
     * @param name
     *        角色名称
     * @param status
     *        状态
     * @param permissionIds
     *        权限编码集合
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param builtIn
     *        是否系统内置
     */
    public RoleInfraResult(String id, String name, String status, Set<String> permissionIds, String createdBy,
            String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.builtIn = builtIn;
    }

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

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取权限编码集合。 */
    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    /** 设置权限编码集合。 */
    public void setPermissionIds(Set<String> permissionIds) {
        this.permissionIds = permissionIds;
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

    /** 是否是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 设置是否系统内置。 */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

}
