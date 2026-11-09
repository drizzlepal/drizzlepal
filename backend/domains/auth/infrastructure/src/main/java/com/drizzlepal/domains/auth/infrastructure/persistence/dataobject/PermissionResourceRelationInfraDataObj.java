package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

import java.time.LocalDateTime;

public class PermissionResourceRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 权限 ID。 */
    private String permissionId;

    /** 资源 ID。 */
    private String resourceId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取权限 ID。 */
    public String getPermissionId() {
        return permissionId;
    }

    /** 设置权限 ID。 */
    public void setPermissionId(String permissionId) {
        this.permissionId = permissionId;
    }

    /** 获取资源 ID。 */
    public String getResourceId() {
        return resourceId;
    }

    /** 设置资源 ID。 */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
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
