package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 登录日志响应体。
 */
public class LoginLogInfraResult implements InfrastructureResponse {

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
     * 事件类型（登录/登出/刷新等）
     */
    private String eventType;

    /**
     * 登录标识（手机号/邮箱/用户名等）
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

    /** 无参构造。 */
    public LoginLogInfraResult() {}

    /** 全参构造。 */
    public LoginLogInfraResult(String id, String traceId, LocalDateTime occurredAt, String eventType, String identifier,
            String userId, String username, String sessionId, String terminal, String deviceId, String clientIp,
            String userAgent, String failReason) {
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
    }

    public String getId() {
        return id;
    }

    public String getTraceId() {
        return traceId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getEventType() {
        return eventType;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTerminal() {
        return terminal;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getClientIp() {
        return clientIp;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getFailReason() {
        return failReason;
    }

}
