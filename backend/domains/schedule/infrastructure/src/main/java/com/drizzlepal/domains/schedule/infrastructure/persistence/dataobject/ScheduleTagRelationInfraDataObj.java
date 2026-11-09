package com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/** 日程-标签关联表数据对象。 */
public class ScheduleTagRelationInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /**
     * 日程标识
     */
    private String scheduleId;

    /**
     * 标签标识
     */
    private String tagId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /** 获取日程标识。 */
    public String getScheduleId() {
        return scheduleId;
    }

    /** 设置日程标识。 */
    public void setScheduleId(String scheduleId) {
        this.scheduleId = scheduleId;
    }

    /** 获取标签标识。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置标签标识。 */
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
