package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

public class AccessTokenPayload {

    private final String userId;

    private final String sessionId;

    private final String username;

    private final LocalDateTime issuedAt;

    private final LocalDateTime expiresAt;

    public AccessTokenPayload(String userId, String sessionId, String username, LocalDateTime issuedAt,
            LocalDateTime expiresAt) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.username = username;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public String getUserId() {
        return userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getUsername() {
        return username;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

}
