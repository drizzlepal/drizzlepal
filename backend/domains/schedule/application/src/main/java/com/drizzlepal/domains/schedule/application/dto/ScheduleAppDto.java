package com.drizzlepal.domains.schedule.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class ScheduleAppDto implements ApplicationDto {

    private final String id;
    private final String ownerId;
    private final String title;
    private final String description;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final boolean allDay;
    private final String location;
    private final String priority;
    private final String status;
    private final List<TagInfoDomainValueObj> tags;

    /**
     * 构造日程结果。
     *
     * @param id
     *        日程ID
     * @param ownerId
     *        拥有者ID
     * @param title
     *        标题
     * @param description
     *        描述
     * @param startTime
     *        开始时间
     * @param endTime
     *        结束时间
     * @param allDay
     *        是否全天
     * @param location
     *        地点
     * @param priority
     *        优先级
     * @param status
     *        状态
     * @param tags
     *        标签列表
     */
    public ScheduleAppDto(String id, String ownerId, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, String priority, String status,
            List<TagInfoDomainValueObj> tags) {
        this.id = id;
        this.ownerId = ownerId;
        this.title = title;
        this.description = description;
        this.startTime = startTime;
        this.endTime = endTime;
        this.allDay = allDay;
        this.location = location;
        this.priority = priority;
        this.status = status;
        this.tags = tags;
    }

    public String getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public boolean isAllDay() {
        return allDay;
    }

    public String getLocation() {
        return location;
    }

    public String getPriority() {
        return priority;
    }

    public String getStatus() {
        return status;
    }

    public List<TagInfoDomainValueObj> getTags() {
        return tags;
    }

}
