package com.drizzlepal.domains.auth.domain.model;

import java.time.LocalDateTime;

public class Session {

    private SessionId id;

    private UserId userId;

    private String deviceType;

    private String deviceId;

    private String clientIp;

    private String userAgent;

    private SessionStatus status;

    private LocalDateTime issuedAt;

    private LocalDateTime lastAccessAt;

    private LocalDateTime expiresAt;

    private LocalDateTime revokedAt;

    public Session(SessionId id, UserId userId, String deviceType, String deviceId, String clientIp, String userAgent,
            SessionStatus status, LocalDateTime issuedAt, LocalDateTime lastAccessAt, LocalDateTime expiresAt,
            LocalDateTime revokedAt) {
        this.id = id;
        this.userId = userId;
        this.deviceType = deviceType;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.status = status;
        this.issuedAt = issuedAt;
        this.lastAccessAt = lastAccessAt;
        this.expiresAt = expiresAt;
        this.revokedAt = revokedAt;
    }

    public SessionId getId() {
        return id;
    }

    public UserId getUserId() {
        return userId;
    }

    public String getDeviceType() {
        return deviceType;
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

    public SessionStatus getStatus() {
        return status;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public LocalDateTime getLastAccessAt() {
        return lastAccessAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

}
