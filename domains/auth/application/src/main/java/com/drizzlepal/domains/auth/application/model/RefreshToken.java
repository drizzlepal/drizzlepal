package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;

public class RefreshToken extends AbstractDomainValueObject {

    private RefreshTokenId id;

    private SessionId sessionId;

    private String tokenHash;

    private LocalDateTime expiresAt;

    private RefreshTokenId rotatedFromId;

    private LocalDateTime revokedAt;

    public RefreshToken(RefreshTokenId id, SessionId sessionId, String tokenHash, LocalDateTime expiresAt,
            RefreshTokenId rotatedFromId, LocalDateTime revokedAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.rotatedFromId = rotatedFromId;
        this.revokedAt = revokedAt;
    }

    public RefreshTokenId getId() {
        return id;
    }

    public SessionId getSessionId() {
        return sessionId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public RefreshTokenId getRotatedFromId() {
        return rotatedFromId;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    public void ensureRefreshTokenValid(LocalDateTime now) {
        if (this.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException("刷新令牌已撤销");
        }
        if (!this.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException("刷新令牌已过期");
        }
    }

}
