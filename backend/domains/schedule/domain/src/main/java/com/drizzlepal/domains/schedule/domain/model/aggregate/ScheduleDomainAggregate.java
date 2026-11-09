package com.drizzlepal.domains.schedule.domain.model.aggregate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.schedule.domain.exception.InvalidScheduleTimeRangeExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;

/** 日程聚合。 */
public class ScheduleDomainAggregate extends AbstractAuditableAggregate {

    /** 日程标识。 */
    private final ScheduleIdDomainValueObj id;

    /** 归属用户标识。 */
    private final String ownerId;

    /** 标题。 */
    private String title;

    /** 描述。 */
    private String description;

    /** 开始时间。 */
    private LocalDateTime startTime;

    /** 结束时间。 */
    private LocalDateTime endTime;

    /** 是否全天。 */
    private boolean allDay;

    /** 地点。 */
    private String location;

    /** 优先级。 */
    private SchedulePriorityDomainEnum priority;

    /** 状态。 */
    private ScheduleStatusDomainEnum status;

    /** 关联标签标识列表。 */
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
    public ScheduleDomainAggregate(ScheduleIdDomainValueObj id, String ownerId, String title, String description,
            LocalDateTime startTime, LocalDateTime endTime, boolean allDay, String location,
            SchedulePriorityDomainEnum priority, ScheduleStatusDomainEnum status) {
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
    public ScheduleDomainAggregate(ScheduleIdDomainValueObj id, String ownerId, String title, String description,
            LocalDateTime startTime, LocalDateTime endTime, boolean allDay, String location,
            SchedulePriorityDomainEnum priority, ScheduleStatusDomainEnum status, List<String> tagIds) {
        this.id = id;
        this.ownerId = requireText(ownerId, "日程归属用户不能为空");
        this.title = requireText(title, "日程标题不能为空");
        this.description = description;
        this.startTime = requireTime(startTime, "日程开始时间不能为空");
        this.endTime = requireTime(endTime, "日程结束时间不能为空");
        validateTimeRange(this.startTime, this.endTime);
        this.allDay = allDay;
        this.location = location;
        this.priority = priority == null ? SchedulePriorityDomainEnum.MEDIUM : priority;
        this.status = status == null ? ScheduleStatusDomainEnum.PENDING : status;
        this.tagIds = normalizeTagIds(tagIds);
    }

    /** 获取日程标识。 */
    public ScheduleIdDomainValueObj getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取标题。 */
    public String getTitle() {
        return title;
    }

    /** 设置标题。 */
    public void setTitle(String title) {
        this.title = requireText(title, "日程标题不能为空");
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取开始时间。 */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    /** 设置开始时间。 */
    public void setStartTime(LocalDateTime startTime) {
        LocalDateTime newStartTime = requireTime(startTime, "日程开始时间不能为空");
        validateTimeRange(newStartTime, endTime);
        this.startTime = newStartTime;
    }

    /** 获取结束时间。 */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /** 设置结束时间。 */
    public void setEndTime(LocalDateTime endTime) {
        LocalDateTime newEndTime = requireTime(endTime, "日程结束时间不能为空");
        validateTimeRange(startTime, newEndTime);
        this.endTime = newEndTime;
    }

    /** 是否全天。 */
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
        this.priority = priority == null ? SchedulePriorityDomainEnum.MEDIUM : priority;
    }

    /** 获取状态。 */
    public ScheduleStatusDomainEnum getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(ScheduleStatusDomainEnum status) {
        this.status = status == null ? ScheduleStatusDomainEnum.PENDING : status;
    }

    /** 获取关联标签标识列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置关联标签标识列表。 */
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
            throw new InvalidScheduleTimeRangeExceptionDomainException();
        }
    }

}
