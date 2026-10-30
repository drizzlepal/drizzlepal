package com.drizzlepal.domains.audit.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 登录日志响应体。
 */
public  class LoginLogInfraResult implements InfrastructureResponse {

    private String id;

    private String traceId;

    private LocalDateTime occurredAt;

    private String eventType;

    private String identifier;

    private String userId;

    private String username;

    private String sessionId;

    private String terminal;

    private String deviceId;

    private String clientIp;

    private String userAgent;

    private String failReason;

    /** 无参构造。 */
    public LoginLogInfraResult () {}

    /** 全参构造。 */
    public LoginLogInfraResult (String id, String traceId, LocalDateTime occurredAt, String eventType, String identifier,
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
