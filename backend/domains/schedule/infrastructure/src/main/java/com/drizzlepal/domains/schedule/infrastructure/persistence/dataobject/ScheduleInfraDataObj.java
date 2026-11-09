package com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("schedule")
public class ScheduleInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 归属人标识
     */
    private String ownerId;

    /**
     * 日程标题
     */
    private String title;

    /**
     * 日程描述
     */
    private String description;

    /**
     * 起始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 是否全天
     */
    private Boolean allDay;

    /**
     * 地点
     */
    private String location;

    /**
     * 优先级
     */
    private String priority;

    /**
     * 状态
     */
    private String status;

    /** 获取归属人标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 设置归属人标识。 */
    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    /** 获取日程标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置日程标题。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取日程描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置日程描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取起始时间。 */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    /** 设置起始时间。 */
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    /** 获取结束时间。 */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /** 设置结束时间。 */
    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    /** 获取是否全天。 */
    public Boolean getAllDay() {
        return allDay;
    }

    /** 设置是否全天。 */
    public void setAllDay(Boolean allDay) {
        this.allDay = allDay;
    }

    /** 获取地点。 */
    public String getLocation() {
        return location;
    }

    /** 设置地点。 */
    public void setLocation(String location) {
        this.location = location;
    }

    /** 获取优先级。 */
    public String getPriority() {
        return priority;
    }

    /** 设置优先级。 */
    public void setPriority(String priority) {
        this.priority = priority;
    }

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

}
