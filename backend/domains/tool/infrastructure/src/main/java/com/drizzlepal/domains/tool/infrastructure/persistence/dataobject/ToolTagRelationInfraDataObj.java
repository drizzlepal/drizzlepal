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

    /** 获取工具标识。 */
    public String getToolId() {
        return toolId;
    }

    /** 设置工具标识。 */
    public void setToolId(String toolId) {
        this.toolId = toolId;
    }

    /** 获取标签标识。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置标签标识。 */
    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

    /** 获取关联创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置关联创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
