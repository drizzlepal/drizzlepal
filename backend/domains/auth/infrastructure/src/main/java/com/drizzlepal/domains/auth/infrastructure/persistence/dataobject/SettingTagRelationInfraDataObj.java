package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 设置项-标签关联表数据对象。 */
public class SettingTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 设置项 ID。 */
    private String settingId;

    /** 标签 ID。 */
    private String tagId;

    /** 创建时间。 */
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
