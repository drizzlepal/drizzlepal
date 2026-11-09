package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 运行日志记录：一条 WARNING/ERROR 级别的系统运行日志（带 traceId，可按链路聚合）。
 */
public class RuntimeLogRecordDomainValueObj implements DomainValueObject {

    /** 运行日志记录 ID。 */
    private final Long id;

    /** 日志发生时间。 */
    private final LocalDateTime occurredAt;

    /** 日志级别，如 WARN/ERROR。 */
    private final String level;

    /** 链路 ID，可按链路聚合。 */
    private final String traceId;

    /** 产生日志的服务名。 */
    private final String service;

    /** 日志器名称。 */
    private final String logger;

    /** 产生日志的线程名。 */
    private final String thread;

    /** 日志消息正文。 */
    private final String message;

    /** 异常堆栈信息。 */
    private final String exception;

    /** 设备 ID。 */
    private final String deviceId;

    /**
     * 构造运行日志记录值对象。
     *
     * @param id        运行日志记录 ID
     * @param occurredAt 日志发生时间
     * @param level     日志级别，如 WARN/ERROR
     * @param traceId   链路 ID
     * @param service   产生日志的服务名
     * @param logger    日志器名称
     * @param thread    产生日志的线程名
     * @param message   日志消息正文
     * @param exception 异常堆栈信息
     * @param deviceId  设备 ID
     */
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

    /** 获取运行日志记录 ID。 */
    public Long getId() {
        return id;
    }

    /** 获取日志发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 获取日志级别，如 WARN/ERROR。 */
    public String getLevel() {
        return level;
    }

    /** 获取链路 ID，可按链路聚合。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取产生日志的服务名。 */
    public String getService() {
        return service;
    }

    /** 获取日志器名称。 */
    public String getLogger() {
        return logger;
    }

    /** 获取产生日志的线程名。 */
    public String getThread() {
        return thread;
    }

    /** 获取日志消息正文。 */
    public String getMessage() {
        return message;
    }

    /** 获取异常堆栈信息。 */
    public String getException() {
        return exception;
    }

    /** 获取设备 ID。 */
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
