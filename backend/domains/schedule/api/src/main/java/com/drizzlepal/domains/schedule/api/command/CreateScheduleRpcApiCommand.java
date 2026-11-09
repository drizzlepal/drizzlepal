package com.drizzlepal.domains.schedule.api.command;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/** 创建日程命令。 */
public class CreateScheduleRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 归属用户标识。
     */
    private final String ownerId;
    /**
     * 标题。
     */
    private final String title;
    /**
     * 描述。
     */
    private final String description;
    /**
     * 开始时间。
     */
    private final LocalDateTime startTime;
    /**
     * 结束时间。
     */
    private final LocalDateTime endTime;
    /**
     * 是否全天。
     */
    private final boolean allDay;
    /**
     * 地点。
     */
    private final String location;
    /**
     * 优先级。
     */
    private final String priority;
    /**
     * 状态。
     */
    private final String status;
    /**
     * 关联标签标识列表。
     */
    private final List<String> tagIds;

    /**
     * 构造创建日程命令。
     *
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
    public CreateScheduleRpcApiCommand(String ownerId, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, String priority, String status,
            List<String> tagIds) {
        this.ownerId = ownerId;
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

    /** 获取日程所属用户 ID。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取日程标题。 */
    public String getTitle() {
        return title;
    }

    /** 获取日程描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取开始时间。 */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    /** 获取结束时间。 */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /** 是否全天日程。 */
    public boolean isAllDay() {
        return allDay;
    }

    /** 获取地点。 */
    public String getLocation() {
        return location;
    }

    /** 获取优先级。 */
    public String getPriority() {
        return priority;
    }

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取标签 ID 列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

}