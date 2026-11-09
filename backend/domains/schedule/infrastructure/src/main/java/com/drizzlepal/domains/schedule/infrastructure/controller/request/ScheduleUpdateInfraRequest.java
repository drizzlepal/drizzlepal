package com.drizzlepal.domains.schedule.infrastructure.controller.request;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ScheduleUpdateInfraRequest implements InfrastructureRequest {

    /**
     * 日程标题
     */
    @NotBlank
    private String title;

    /**
     * 日程描述
     */
    private String description;

    /**
     * 起始时间
     */
    @NotNull
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @NotNull
    private LocalDateTime endTime;

    /**
     * 是否全天
     */
    private boolean allDay;

    /**
     * 地点
     */
    private String location;

    /**
     * 优先级
     */
    private SchedulePriorityDomainEnum priority;

    /**
     * 状态
     */
    private ScheduleStatusDomainEnum status;

    /**
     * 标签标识列表
     */
    private List<String> tagIds;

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

    /** 是否是否全天。 */
    public boolean isAllDay() {
        return allDay;
    }

    /** 设置是否全天。 */
    public void setAllDay(boolean allDay) {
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
    public SchedulePriorityDomainEnum getPriority() {
        return priority;
    }

    /** 设置优先级。 */
    public void setPriority(SchedulePriorityDomainEnum priority) {
        this.priority = priority;
    }

    /** 获取状态。 */
    public ScheduleStatusDomainEnum getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(ScheduleStatusDomainEnum status) {
        this.status = status;
    }

    /** 获取标签标识列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置标签标识列表。 */
    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

}
