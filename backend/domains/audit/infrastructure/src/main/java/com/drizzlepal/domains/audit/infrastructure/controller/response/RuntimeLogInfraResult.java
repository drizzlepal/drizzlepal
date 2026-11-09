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

    /** 获取主键ID（数据库自增）。 */
    public Long getId() {
        return id;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 获取日志级别（WARN/ERROR等）。 */
    public String getLevel() {
        return level;
    }

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取服务标识。 */
    public String getService() {
        return service;
    }

    /** 获取Logger名称。 */
    public String getLogger() {
        return logger;
    }

    /** 获取线程名。 */
    public String getThread() {
        return thread;
    }

    /** 获取日志消息。 */
    public String getMessage() {
        return message;
    }

    /** 获取异常堆栈摘要。 */
    public String getException() {
        return exception;
    }

    /** 获取设备编码。 */
    public String getDeviceId() {
        return deviceId;
    }

}
