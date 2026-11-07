package com.drizzlepal.domains.tool.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 工具-标签关联表数据对象。 */
public class ToolTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 工具标识。 */
    private String toolId;

    /** 标签标识。 */
    private String tagId;

    /** 关联创建时间。 */
    private LocalDateTime createdAt;

    public String getToolId() {
        return toolId;
    }

    public void setToolId(String toolId) {
        this.toolId = toolId;
    }

    public String getTagId() {
        return tagId;
    }

    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
