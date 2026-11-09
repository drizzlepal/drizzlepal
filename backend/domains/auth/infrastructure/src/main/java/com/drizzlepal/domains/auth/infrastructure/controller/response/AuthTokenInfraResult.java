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

    /** 构造AuthTokenInfraResult。 */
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

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取会话 ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 设置会话 ID。 */
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    /** 获取访问令牌。 */
    public String getAccessToken() {
        return accessToken;
    }

    /** 设置访问令牌。 */
    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    /** 获取访问令牌过期时间。 */
    public LocalDateTime getAccessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }

    /** 设置访问令牌过期时间。 */
    public void setAccessTokenExpiresAt(LocalDateTime accessTokenExpiresAt) {
        this.accessTokenExpiresAt = accessTokenExpiresAt;
    }

    /** 获取刷新令牌。 */
    public String getRefreshToken() {
        return refreshToken;
    }

    /** 设置刷新令牌。 */
    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    /** 获取刷新令牌过期时间。 */
    public LocalDateTime getRefreshTokenExpiresAt() {
        return refreshTokenExpiresAt;
    }

    /** 设置刷新令牌过期时间。 */
    public void setRefreshTokenExpiresAt(LocalDateTime refreshTokenExpiresAt) {
        this.refreshTokenExpiresAt = refreshTokenExpiresAt;
    }

}
