package com.drizzlepal.domains.content.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 内容-标签关联表数据对象。 */
public class ContentTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 内容 ID。 */
    private String contentId;

    /** 标签 ID。 */
    private String tagId;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取内容 ID。 */
    public String getContentId() {
        return contentId;
    }

    /** 设置内容 ID。 */
    public void setContentId(String contentId) {
        this.contentId = contentId;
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
