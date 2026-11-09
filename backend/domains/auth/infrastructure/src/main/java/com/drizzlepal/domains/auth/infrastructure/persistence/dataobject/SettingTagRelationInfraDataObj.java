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

    /** 获取设置项 ID。 */
    public String getSettingId() {
        return settingId;
    }

    /** 设置设置项 ID。 */
    public void setSettingId(String settingId) {
        this.settingId = settingId;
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
