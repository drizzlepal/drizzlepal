package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 审计日志响应体。
 */
public class AuditInfraResult implements InfrastructureResponse {

    /**
     * 主键ID
     */
    private String id;

    /**
     * 链路追踪标识
     */
    private String traceId;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 事件类型（审计事件等）
     */
    private String eventType;

    /**
     * 审计标识（手机号/邮箱/用户名等）
     */
    private String identifier;

    /**
     * 用户编码
     */
    private String userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 会话编码
     */
    private String sessionId;

    /**
     * 终端类型（Web/App等）
     */
    private String terminal;

    /**
     * 设备编码
     */
    private String deviceId;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 用户代理字符串
     */
    private String userAgent;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 资源标识（权限审计事件的资源编码）
     */
    private String resourceId;

    /**
     * 操作结果（granted/denied/resolved 等）
     */
    private String result;

    /**
     * 详情（失败原因或补充说明）
     */
    private String detail;

    /** 无参构造。 */
    public AuditInfraResult() {}

    /** 全参构造。 */
    public AuditInfraResult(String id, String traceId, LocalDateTime occurredAt, String eventType, String identifier,
            String userId, String username, String sessionId, String terminal, String deviceId, String clientIp,
            String userAgent, String failReason, String resourceId, String result, String detail) {
        this.id = id;
        this.traceId = traceId;
        this.occurredAt = occurredAt;
        this.eventType = eventType;
        this.identifier = identifier;
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.terminal = terminal;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.failReason = failReason;
        this.resourceId = resourceId;
        this.result = result;
        this.detail = detail;
    }

    /** 获取主键ID。 */
    public String getId() {
        return id;
    }

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 获取事件类型（审计事件等）。 */
    public String getEventType() {
        return eventType;
    }

    /** 获取审计标识（手机号/邮箱/用户名等）。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取用户编码。 */
    public String getUserId() {
        return userId;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 获取会话编码。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取终端类型（Web/App等）。 */
    public String getTerminal() {
        return terminal;
    }

    /** 获取设备编码。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取客户端IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取用户代理字符串。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 获取失败原因。 */
    public String getFailReason() {
        return failReason;
    }

    /** 获取资源标识（权限审计事件的资源编码）。 */
    public String getResourceId() {
        return resourceId;
    }

    /** 获取操作结果（granted/denied/resolved 等）。 */
    public String getResult() {
        return result;
    }

    /** 获取详情（失败原因或补充说明）。 */
    public String getDetail() {
        return detail;
    }

}
