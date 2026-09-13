package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidSessionException;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public class Session extends AbstractDomainValueObject {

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

    /**
     * 撤销会话：启用 → 已撤销。启用时才发生迁移，已撤销/已过期视为终止态幂等，避免重复登出报错。
     */
    public void revoke() {
        if (this.status != SessionStatus.ACTIVE) {
            return;
        }
        this.status = SessionStatus.REVOKED;
        this.revokedAt = LocalDateTime.now();
    }

    /**
     * 将会话置为过期：启用 → 已过期。启用时才发生迁移，已撤销/已过期视为终止态幂等。
     */
    public void expire() {
        if (this.status != SessionStatus.ACTIVE) {
            return;
        }
        this.status = SessionStatus.EXPIRED;
    }

    public void ensureSessionValid(LocalDateTime now) {
        if (this.getStatus() != SessionStatus.ACTIVE) {
            throw new InvalidSessionException("会话已失效");
        }
        if (this.getRevokedAt() != null) {
            throw new InvalidSessionException("会话已撤销");
        }
        if (!this.getExpiresAt().isAfter(now)) {
            throw new InvalidSessionException("会话已过期");
        }
    }

}
