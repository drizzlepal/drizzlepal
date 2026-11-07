package com.drizzlepal.commons.security;

import java.time.LocalDateTime;

/**
 * 访问令牌载荷：仅承载用户身份信息，不包含授权信息（角色/权限/资源）。
 */
public class AccessToken {

    /**
     * 用户 ID。
     */
    private final String userId;

    /**
     * 会话 ID。
     */
    private final String sessionId;

    /**
     * 用户名。
     */
    private final String username;

    /**
     * 令牌签发时间。
     */
    private final LocalDateTime issuedAt;

    /**
     * 令牌过期时间。
     */
    private final LocalDateTime expiresAt;

    /**
     * 构造访问令牌载荷。
     *
     * @param userId
     *        用户 ID
     * @param sessionId
     *        会话 ID
     * @param username
     *        用户名
     * @param issuedAt
     *        签发时间
     * @param expiresAt
     *        过期时间
     */
    public AccessToken(String userId, String sessionId, String username, LocalDateTime issuedAt,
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
