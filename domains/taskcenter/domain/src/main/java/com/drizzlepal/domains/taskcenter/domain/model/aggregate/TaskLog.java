package com.drizzlepal.domains.taskcenter.domain.model.aggregate;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractDomainAggregate;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskLogLevel;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskLogId;

/** 任务日志聚合。 */
public class TaskLog extends AbstractDomainAggregate {

    private final TaskLogId id;

    private final TaskExecutionId taskExecutionId;

    private TaskLogLevel level;

    private String message;

    private LocalDateTime createdAt;

    public TaskLog(TaskLogId id, TaskExecutionId taskExecutionId, TaskLogLevel level, String message) {
        this.id = id;
        this.taskExecutionId = taskExecutionId;
        this.level = level == null ? TaskLogLevel.INFO : level;
        this.message = message;
        this.createdAt = LocalDateTime.now();
    }

    public TaskLogId getId() {
        return id;
    }

    public TaskExecutionId getTaskExecutionId() {
        return taskExecutionId;
    }

    public TaskLogLevel getLevel() {
        return level;
    }

    public void setLevel(TaskLogLevel level) {
        this.level = level == null ? TaskLogLevel.INFO : level;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
