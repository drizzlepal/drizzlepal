package com.drizzlepal.domains.schedule.application.result;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;

public class ScheduleResult extends AbstractApplicationResult {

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
    private final List<TagInfo> tags;

    public ScheduleResult(String id, String ownerId, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, String priority, String status,
            List<TagInfo> tags) {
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

    public List<TagInfo> getTags() {
        return tags;
    }

}
