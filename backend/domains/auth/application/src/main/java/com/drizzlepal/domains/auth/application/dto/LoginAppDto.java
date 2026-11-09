package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class LoginAppDto implements ApplicationDto {

    /**
     * 用户标识（用户名或用户ID）
     */
    private final String identifier;

    /**
     * 密码
     */
    private final String password;

    /**
     * 设备类型
     */
    private final String deviceType;

    /**
     * 设备标识
     */
    private final String deviceId;

    /**
     * 客户端IP
     */
    private final String clientIp;

    /**
     * 用户代理
     */
    private final String userAgent;

    /**
     * 构造登录命令。
     *
     * @param identifier
     *        用户标识（用户名或用户ID）
     * @param password
     *        密码
     * @param deviceType
     *        设备类型
     * @param deviceId
     *        设备标识
     * @param clientIp
     *        客户端IP
     * @param userAgent
     *        用户代理
     */
    public LoginAppDto(String identifier, String password, String deviceType, String deviceId, String clientIp,
            String userAgent) {
        this.identifier = identifier;
        this.password = password;
        this.deviceType = deviceType;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
    }

    /** 获取用户标识（用户名或用户ID）。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取密码。 */
    public String getPassword() {
        return password;
    }

    /** 获取设备类型。 */
    public String getDeviceType() {
        return deviceType;
    }

    /** 获取设备标识。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取客户端IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取用户代理。 */
    public String getUserAgent() {
        return userAgent;
    }

}
