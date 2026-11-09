package com.drizzlepal.domains.schedule.api.result;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.api.result.RpcApiResult;

/** 日程结果。 */
public class ScheduleRpcApiResult implements RpcApiResult {

    private static final long serialVersionUID = 1L;

    /**
     * 标识。
     */
    private final String id;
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
     * 关联标签结果列表。
     */
    private final List<ScheduleTagRpcApiResult> tags;

    /**
     * 构造日程结果。
     *
     * @param id
     *        标识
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
     * @param tags
     *        关联标签结果列表
     */
    public ScheduleRpcApiResult(String id, String ownerId, String title, String description, LocalDateTime startTime,
            LocalDateTime endTime, boolean allDay, String location, String priority, String status,
            List<ScheduleTagRpcApiResult> tags) {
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

    /** 获取日程 ID。 */
    public String getId() {
        return id;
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

    /** 获取标签列表。 */
    public List<ScheduleTagRpcApiResult> getTags() {
        return tags;
    }

}
