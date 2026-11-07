package com.drizzlepal.domains.auth.infrastructure.controller.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

@Schema(description = "认证令牌响应")
public class AuthTokenInfraResult implements InfrastructureResponse {

    /** 用户 ID。 */
    @Schema(description = "用户 ID")
    private String userId;

    /** 会话 ID。 */
    @Schema(description = "会话 ID")
    private String sessionId;

    /** 访问令牌。 */
    @Schema(description = "访问令牌")
    private String accessToken;

    /** 访问令牌过期时间。 */
    @Schema(description = "访问令牌过期时间")
    private LocalDateTime accessTokenExpiresAt;

    /** 刷新令牌。 */
    @Schema(description = "刷新令牌")
    private String refreshToken;

    /** 刷新令牌过期时间。 */
    @Schema(description = "刷新令牌过期时间")
    private LocalDateTime refreshTokenExpiresAt;

    public AuthTokenInfraResult() {}

    /**
     * 构造 认证令牌响应。
     *
     * @param userId
     *        用户 ID
     * @param sessionId
     *        会话 ID
     * @param accessToken
     *        访问令牌
     * @param accessTokenExpiresAt
     *        访问令牌过期时间
     * @param refreshToken
     *        刷新令牌
     * @param refreshTokenExpiresAt
     *        刷新令牌过期时间
     */
    public AuthTokenInfraResult(String userId, String sessionId, String accessToken, LocalDateTime accessTokenExpiresAt,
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

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public LocalDateTime getAccessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }

    public void setAccessTokenExpiresAt(LocalDateTime accessTokenExpiresAt) {
        this.accessTokenExpiresAt = accessTokenExpiresAt;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public LocalDateTime getRefreshTokenExpiresAt() {
        return refreshTokenExpiresAt;
    }

    public void setRefreshTokenExpiresAt(LocalDateTime refreshTokenExpiresAt) {
        this.refreshTokenExpiresAt = refreshTokenExpiresAt;
    }

}
