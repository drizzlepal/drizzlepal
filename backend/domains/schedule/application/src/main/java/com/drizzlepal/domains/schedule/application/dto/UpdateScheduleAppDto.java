package com.drizzlepal.domains.schedule.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;

public class UpdateScheduleAppDto implements ApplicationDto {

    /**
     * 日程ID
     */
    private final String id;
    /**
     * 标题
     */
    private final String title;
    /**
     * 描述
     */
    private final String description;
    /**
     * 开始时间
     */
    private final LocalDateTime startTime;
    /**
     * 结束时间
     */
    private final LocalDateTime endTime;
    /**
     * 是否全天
     */
    private final boolean allDay;
    /**
     * 地点
     */
    private final String location;
    /**
     * 优先级
     */
    private final SchedulePriorityDomainEnum priority;
    /**
     * 状态
     */
    private final ScheduleStatusDomainEnum status;
    /**
     * 标签ID列表
     */
    private final List<String> tagIds;

    /**
     * 构造更新日程命令。
     *
     * @param id
     *        日程ID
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
     * @param tagIds
     *        标签ID列表
     */
    public UpdateScheduleAppDto(String id, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, SchedulePriorityDomainEnum priority,
            ScheduleStatusDomainEnum status, List<String> tagIds) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.startTime = startTime;
        this.endTime = endTime;
        this.allDay = allDay;
        this.location = location;
        this.priority = priority;
        this.status = status;
        this.tagIds = tagIds;
    }

    public String getId() {
        return id;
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

    public SchedulePriorityDomainEnum getPriority() {
        return priority;
    }

    public ScheduleStatusDomainEnum getStatus() {
        return status;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

}
