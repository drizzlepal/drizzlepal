package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

import java.time.LocalDateTime;

/** 组织-标签关联表数据对象。 */
public class OrganizationTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 组织 ID。 */
    private String organizationId;

    /** 标签 ID。 */
    private String tagId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取组织 ID。 */
    public String getOrganizationId() {
        return organizationId;
    }

    /** 设置组织 ID。 */
    public void setOrganizationId(String organizationId) {
        this.organizationId = organizationId;
    }

    /** 获取标签 ID。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置标签 ID。 */
    public void setTagId(String tagId) {
        this.tagId = tagId;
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
