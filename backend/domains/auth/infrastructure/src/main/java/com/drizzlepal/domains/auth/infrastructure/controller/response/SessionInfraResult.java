package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "登录会话响应")
public class SessionInfraResult implements InfrastructureResponse {

    /** 会话 ID。 */
    @Schema(description = "会话 ID")
    private String sessionId;

    /** 设备类型（WEB/APP 等）。 */
    @Schema(description = "设备类型")
    private String deviceType;

    /** 设备 ID。 */
    @Schema(description = "设备 ID")
    private String deviceId;

    /** 登录客户端 IP。 */
    @Schema(description = "登录客户端 IP")
    private String clientIp;

    /** 登录 User-Agent。 */
    @Schema(description = "登录 User-Agent")
    private String userAgent;

    /** 是否当前会话。 */
    @Schema(description = "是否当前会话")
    private boolean current;

    /** 签发时间。 */
    @Schema(description = "签发时间")
    private String issuedAt;

    /** 最后访问时间。 */
    @Schema(description = "最后访问时间")
    private String lastAccessAt;

    /** 过期时间。 */
    @Schema(description = "过期时间")
    private String expiresAt;

    /**
     * 构造登录会话响应。
     *
     * @param sessionId    会话 ID
     * @param deviceType   设备类型
     * @param deviceId     设备 ID
     * @param clientIp     客户端 IP
     * @param userAgent    User-Agent
     * @param current      是否当前会话
     * @param issuedAt     签发时间
     * @param lastAccessAt 最后访问时间
     * @param expiresAt    过期时间
     */
    public SessionInfraResult(String sessionId, String deviceType, String deviceId, String clientIp, String userAgent,
            boolean current, String issuedAt, String lastAccessAt, String expiresAt) {
        this.sessionId = sessionId;
        this.deviceType = deviceType;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.current = current;
        this.issuedAt = issuedAt;
        this.lastAccessAt = lastAccessAt;
        this.expiresAt = expiresAt;
    }

    /** 获取会话 ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取设备类型。 */
    public String getDeviceType() {
        return deviceType;
    }

    /** 获取设备 ID。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取客户端 IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取 User-Agent。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 是否当前会话。 */
    public boolean isCurrent() {
        return current;
    }

    /** 获取签发时间。 */
    public String getIssuedAt() {
        return issuedAt;
    }

    /** 获取最后访问时间。 */
    public String getLastAccessAt() {
        return lastAccessAt;
    }

    /** 获取过期时间。 */
    public String getExpiresAt() {
        return expiresAt;
    }

}
