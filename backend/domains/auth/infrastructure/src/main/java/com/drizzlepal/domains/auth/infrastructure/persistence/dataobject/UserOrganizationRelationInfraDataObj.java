package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

public class UserOrganizationRelationInfraDataObj implements InfrastructureDataObject {

    /** 主键 ID。 */
    private Long id;

    /** 用户 ID。 */
    private String userId;

    /** 组织 ID。 */
    private String organizationId;

    /** 是否主组织。 */
    private Boolean isPrimary;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取主键 ID。 */
    public Long getId() {
        return id;
    }

    /** 设置主键 ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取组织 ID。 */
    public String getOrganizationId() {
        return organizationId;
    }

    /** 设置组织 ID。 */
    public void setOrganizationId(String organizationId) {
        this.organizationId = organizationId;
    }

    /** 获取是否主组织。 */
    public Boolean getIsPrimary() {
        return isPrimary;
    }

    /** 设置是否主组织。 */
    public void setIsPrimary(Boolean isPrimary) {
        this.isPrimary = isPrimary;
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
