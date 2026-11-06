package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 运行日志记录：一条 WARNING/ERROR 级别的系统运行日志（带 traceId，可按链路聚合）。
 */
public class RuntimeLogRecordDomainValueObj implements DomainValueObject {

    private final Long id;

    private final LocalDateTime occurredAt;

    private final String level;

    private final String traceId;

    private final String service;

    private final String logger;

    private final String thread;

    private final String message;

    private final String exception;

    private final String deviceId;

    public RuntimeLogRecordDomainValueObj(Long id, LocalDateTime occurredAt, String level, String traceId,
            String service, String logger, String thread, String message, String exception,
            String deviceId) {
        this.id = id;
        this.occurredAt = occurredAt;
        this.level = level;
        this.traceId = traceId;
        this.service = service;
        this.logger = logger;
        this.thread = thread;
        this.message = message;
        this.exception = exception;
        this.deviceId = deviceId;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getLevel() {
        return level;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getService() {
        return service;
    }

    public String getLogger() {
        return logger;
    }

    public String getThread() {
        return thread;
    }

    public String getMessage() {
        return message;
    }

    public String getException() {
        return exception;
    }

    public String getDeviceId() {
        return deviceId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RuntimeLogRecordDomainValueObj that = (RuntimeLogRecordDomainValueObj) o;
        return id.equals(that.id) && occurredAt.equals(that.occurredAt) && level.equals(that.level)
                && traceId.equals(that.traceId) && service.equals(that.service) && logger.equals(that.logger)
                && thread.equals(that.thread) && message.equals(that.message) && exception.equals(that.exception)
                && deviceId.equals(that.deviceId);
    }

    @Override
    public int hashCode() {
        int result = id.hashCode();
        result = 31 * result + occurredAt.hashCode();
        result = 31 * result + level.hashCode();
        result = 31 * result + traceId.hashCode();
        result = 31 * result + service.hashCode();
        result = 31 * result + logger.hashCode();
        result = 31 * result + thread.hashCode();
        result = 31 * result + message.hashCode();
        result = 31 * result + exception.hashCode();
        result = 31 * result + deviceId.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "RuntimeLogRecordDomainValueObj{id=" + id + ", occurredAt=" + occurredAt + ", level='" + level
                + "', traceId='" + traceId + "', service='" + service + "', logger='" + logger + "', thread='"
                + thread + "', message='" + message + "', exception='" + exception + "', deviceId='" + deviceId + "'}";
    }

}
