package com.drizzlepal.domains.schedule.domain.model.aggregate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.schedule.domain.exception.InvalidScheduleTimeRangeException;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;

/** 日程聚合。 */
public class Schedule extends AbstractAuditableAggregate {

    private final ScheduleId id;

    private final String ownerId;

    private String title;

    private String description;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private boolean allDay;

    private String location;

    private SchedulePriority priority;

    private ScheduleStatus status;

    private List<String> tagIds;

    /**
     * 构造日程聚合（无标签）。
     *
     * @param id
     *        日程标识
     * @param ownerId
     *        归属用户标识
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
     */
    public Schedule(ScheduleId id, String ownerId, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, SchedulePriority priority, ScheduleStatus status) {
        this(id, ownerId, title, description, startTime, endTime, allDay, location, priority, status, List.of());
    }

    /**
     * 构造日程聚合（含标签）。
     *
     * @param id
     *        日程标识
     * @param ownerId
     *        归属用户标识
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
     *        关联标签标识列表
     */
    public Schedule(ScheduleId id, String ownerId, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, SchedulePriority priority, ScheduleStatus status,
            List<String> tagIds) {
        this.id = id;
        this.ownerId = requireText(ownerId, "日程归属用户不能为空");
        this.title = requireText(title, "日程标题不能为空");
        this.description = description;
        this.startTime = requireTime(startTime, "日程开始时间不能为空");
        this.endTime = requireTime(endTime, "日程结束时间不能为空");
        validateTimeRange(this.startTime, this.endTime);
        this.allDay = allDay;
        this.location = location;
        this.priority = priority == null ? SchedulePriority.MEDIUM : priority;
        this.status = status == null ? ScheduleStatus.PENDING : status;
        this.tagIds = normalizeTagIds(tagIds);
    }

    public ScheduleId getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = requireText(title, "日程标题不能为空");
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

    /**
     * 设置开始时间（同时校验时间范围合法性）。
     *
     * @param startTime
     *        开始时间
     */
    public void setStartTime(LocalDateTime startTime) {
        LocalDateTime newStartTime = requireTime(startTime, "日程开始时间不能为空");
        validateTimeRange(newStartTime, endTime);
        this.startTime = newStartTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    /**
     * 设置结束时间（同时校验时间范围合法性）。
     *
     * @param endTime
     *        结束时间
     */
    public void setEndTime(LocalDateTime endTime) {
        LocalDateTime newEndTime = requireTime(endTime, "日程结束时间不能为空");
        validateTimeRange(startTime, newEndTime);
        this.endTime = newEndTime;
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

    public SchedulePriority getPriority() {
        return priority;
    }

    public void setPriority(SchedulePriority priority) {
        this.priority = priority == null ? SchedulePriority.MEDIUM : priority;
    }

    public ScheduleStatus getStatus() {
        return status;
    }

    public void setStatus(ScheduleStatus status) {
        this.status = status == null ? ScheduleStatus.PENDING : status;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = normalizeTagIds(tagIds);
    }

    private List<String> normalizeTagIds(List<String> tagIds) {
        if (tagIds == null) {
            return List.of();
        }
        return tagIds.stream().filter(Objects::nonNull).distinct().toList();
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private LocalDateTime requireTime(LocalDateTime value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private void validateTimeRange(LocalDateTime start, LocalDateTime end) {
        if (end.isBefore(start)) {
            throw new InvalidScheduleTimeRangeException();
        }
    }

}
