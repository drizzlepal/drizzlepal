package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

import java.time.LocalDateTime;

public class UserRoleRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 用户 ID。 */
    private String userId;

    /** 角色 ID。 */
    private String roleId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取角色 ID。 */
    public String getRoleId() {
        return roleId;
    }

    /** 设置角色 ID。 */
    public void setRoleId(String roleId) {
        this.roleId = roleId;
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
