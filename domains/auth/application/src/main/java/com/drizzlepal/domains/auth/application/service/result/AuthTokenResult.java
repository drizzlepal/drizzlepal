package com.drizzlepal.domains.auth.application.service.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;

public class AuthTokenResult extends AbstractApplicationResult {

    private final String userId;

    private final String sessionId;

    private final String accessToken;

    private final LocalDateTime accessTokenExpiresAt;

    private final String refreshToken;

    private final LocalDateTime refreshTokenExpiresAt;

    /**
     * 构造认证令牌结果。
     *
     * @param userId
     *        用户ID
     * @param sessionId
     *        会话ID
     * @param accessToken
     *        访问令牌
     * @param accessTokenExpiresAt
     *        访问令牌过期时间
     * @param refreshToken
     *        刷新令牌
     * @param refreshTokenExpiresAt
     *        刷新令牌过期时间
     */
    public AuthTokenResult(String userId, String sessionId, String accessToken, LocalDateTime accessTokenExpiresAt,
            String refreshToken, LocalDateTime refreshTokenExpiresAt) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.accessToken = accessToken;
        this.accessTokenExpiresAt = accessTokenExpiresAt;
        this.refreshToken = refreshToken;
        this.refreshTokenExpiresAt = refreshTokenExpiresAt;
    }

    public String getUserId() {
        return userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public LocalDateTime getAccessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public LocalDateTime getRefreshTokenExpiresAt() {
        return refreshTokenExpiresAt;
    }

}
