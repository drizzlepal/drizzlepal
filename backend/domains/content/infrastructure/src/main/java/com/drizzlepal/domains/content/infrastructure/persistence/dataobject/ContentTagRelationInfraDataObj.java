package com.drizzlepal.domains.content.infrastructure.persistence.dataobject;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 内容-标签关联表数据对象。 */
public  class ContentTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    private String contentId;

    private String tagId;

    private LocalDateTime createdAt;

    public String getContentId() {
        return contentId;
    }

    public void setContentId(String contentId) {
        this.contentId = contentId;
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
