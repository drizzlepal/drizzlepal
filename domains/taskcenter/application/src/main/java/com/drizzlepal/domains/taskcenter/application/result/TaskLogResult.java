package com.drizzlepal.domains.taskcenter.application.result;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskLogLevel;

/** 任务日志结果。 */
public class TaskLogResult extends AbstractApplicationResult {

    private final String id;
    private final String taskExecutionId;
    private final TaskLogLevel level;
    private final String message;
    private final LocalDateTime createdAt;

    public TaskLogResult(String id, String taskExecutionId, TaskLogLevel level, String message,
            LocalDateTime createdAt) {
        this.id = id;
        this.taskExecutionId = taskExecutionId;
        this.level = level;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getTaskExecutionId() {
        return taskExecutionId;
    }

    public TaskLogLevel getLevel() {
        return level;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
