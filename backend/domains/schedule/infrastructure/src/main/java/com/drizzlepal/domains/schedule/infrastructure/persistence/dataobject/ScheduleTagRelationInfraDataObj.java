package com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 日程-标签关联表数据对象。 */
public class ScheduleTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    private String scheduleId;

    private String tagId;

    private LocalDateTime createdAt;

    public String getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(String scheduleId) {
        this.scheduleId = scheduleId;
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
