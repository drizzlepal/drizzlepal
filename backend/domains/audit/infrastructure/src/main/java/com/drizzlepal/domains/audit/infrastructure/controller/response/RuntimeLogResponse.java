package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.time.LocalDateTime;

/**
 * 运行日志响应体。
 */
public class RuntimeLogResponse {

    private Long id;

    private LocalDateTime occurredAt;

    private String level;

    private String traceId;

    private String service;

    private String logger;

    private String thread;

    private String message;

    private String exception;

    private String deviceId;

    /** 无参构造。 */
    public RuntimeLogResponse() {}

    /** 全参构造。 */
    public RuntimeLogResponse(Long id, LocalDateTime occurredAt, String level, String traceId, String service,
            String logger, String thread, String message, String exception, String deviceId) {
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

}
