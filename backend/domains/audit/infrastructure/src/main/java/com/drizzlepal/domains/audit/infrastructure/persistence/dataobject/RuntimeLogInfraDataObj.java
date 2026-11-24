package com.drizzlepal.domains.audit.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 运行日志持久化对象（不可变事件，主键数据库自增）。
 */
@TableName("audit.runtime_logs")
public class RuntimeLogInfraDataObj implements InfrastructureDataObject {

    /**
     * 主键ID（数据库自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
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

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /** 获取主键ID（数据库自增）。 */
    public Long getId() {
        return id;
    }

    /** 设置主键ID（数据库自增）。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 设置事件发生时间。 */
    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    /** 获取日志级别（WARN/ERROR等）。 */
    public String getLevel() {
        return level;
    }

    /** 设置日志级别（WARN/ERROR等）。 */
    public void setLevel(String level) {
        this.level = level;
    }

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 设置链路追踪标识。 */
    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    /** 获取服务标识。 */
    public String getService() {
        return service;
    }

    /** 设置服务标识。 */
    public void setService(String service) {
        this.service = service;
    }

    /** 获取Logger名称。 */
    public String getLogger() {
        return logger;
    }

    /** 设置Logger名称。 */
    public void setLogger(String logger) {
        this.logger = logger;
    }

    /** 获取线程名。 */
    public String getThread() {
        return thread;
    }

    /** 设置线程名。 */
    public void setThread(String thread) {
        this.thread = thread;
    }

    /** 获取日志消息。 */
    public String getMessage() {
        return message;
    }

    /** 设置日志消息。 */
    public void setMessage(String message) {
        this.message = message;
    }

    /** 获取异常堆栈摘要。 */
    public String getException() {
        return exception;
    }

    /** 设置异常堆栈摘要。 */
    public void setException(String exception) {
        this.exception = exception;
    }

    /** 获取设备编码。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 设置设备编码。 */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
