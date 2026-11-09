package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class AuthTokenAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String userId;

    /**
     * 会话ID
     */
    private final String sessionId;

    /**
     * 访问令牌
     */
    private final String accessToken;

    /**
     * 访问令牌过期时间
     */
    private final LocalDateTime accessTokenExpiresAt;

    /**
     * 刷新令牌
     */
    private final String refreshToken;

    /**
     * 刷新令牌过期时间
     */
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
    public AuthTokenAppDto(String userId, String sessionId, String accessToken, LocalDateTime accessTokenExpiresAt,
            String refreshToken, LocalDateTime refreshTokenExpiresAt) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.accessToken = accessToken;
        this.accessTokenExpiresAt = accessTokenExpiresAt;
        this.refreshToken = refreshToken;
        this.refreshTokenExpiresAt = refreshTokenExpiresAt;
    }

    /** 获取用户ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取会话ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取访问令牌。 */
    public String getAccessToken() {
        return accessToken;
    }

    /** 获取访问令牌过期时间。 */
    public LocalDateTime getAccessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }

    /** 获取刷新令牌。 */
    public String getRefreshToken() {
        return refreshToken;
    }

    /** 获取刷新令牌过期时间。 */
    public LocalDateTime getRefreshTokenExpiresAt() {
        return refreshTokenExpiresAt;
    }

}
