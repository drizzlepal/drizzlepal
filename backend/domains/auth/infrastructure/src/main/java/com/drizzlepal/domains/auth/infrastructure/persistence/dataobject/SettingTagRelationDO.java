package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 设置项-标签关联表数据对象。 */
public class SettingTagRelationDO extends BaseDO {

    private String settingId;

    private String tagId;

    private LocalDateTime createdAt;

    public String getSettingId() {
        return settingId;
    }

    public void setSettingId(String settingId) {
        this.settingId = settingId;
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
