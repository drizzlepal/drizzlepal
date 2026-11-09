package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

import java.time.LocalDateTime;

public class RolePermissionRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 角色 ID。 */
    private String roleId;

    /** 权限 ID。 */
    private String permissionId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取角色 ID。 */
    public String getRoleId() {
        return roleId;
    }

    /** 设置角色 ID。 */
    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }

    /** 获取权限 ID。 */
    public String getPermissionId() {
        return permissionId;
    }

    /** 设置权限 ID。 */
    public void setPermissionId(String permissionId) {
        this.permissionId = permissionId;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
