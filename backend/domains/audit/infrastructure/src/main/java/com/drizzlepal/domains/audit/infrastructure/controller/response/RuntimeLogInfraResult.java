package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 运行日志响应体。
 */
public class RuntimeLogInfraResult implements InfrastructureResponse {

    /**
     * 主键ID（数据库自增）
     */
    private Long id;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 日志级别（WARN/ERROR等）
     */
    private String level;

    /**
     * 链路追踪标识
     */
    private String traceId;

    /**
     * 服务标识
     */
    private String service;

    /**
     * Logger名称
     */
    private String logger;

    /**
     * 线程名
     */
    private String thread;

    /**
     * 日志消息
     */
    private String message;

    /**
     * 异常堆栈摘要
     */
    private String exception;

    /**
     * 设备编码
     */
    private String deviceId;

    /** 无参构造。 */
    public RuntimeLogInfraResult() {}

    /** 全参构造。 */
    public RuntimeLogInfraResult(Long id, LocalDateTime occurredAt, String level, String traceId, String service,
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
