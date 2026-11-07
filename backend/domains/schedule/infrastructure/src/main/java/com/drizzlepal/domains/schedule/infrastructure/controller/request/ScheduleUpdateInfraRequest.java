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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public boolean isAllDay() {
        return allDay;
    }

    public void setAllDay(boolean allDay) {
        this.allDay = allDay;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public SchedulePriorityDomainEnum getPriority() {
        return priority;
    }

    public void setPriority(SchedulePriorityDomainEnum priority) {
        this.priority = priority;
    }

    public ScheduleStatusDomainEnum getStatus() {
        return status;
    }

    public void setStatus(ScheduleStatusDomainEnum status) {
        this.status = status;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds;
    }

}
