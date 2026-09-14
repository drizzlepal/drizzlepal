package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class LoginCommand extends AbstractApplicationCommand {

    private final String identifier;

    private final String password;

    private final String deviceType;

    private final String deviceId;

    private final String clientIp;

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
    public LoginCommand(String identifier, String password, String deviceType, String deviceId, String clientIp,
            String userAgent) {
        this.identifier = identifier;
        this.password = password;
        this.deviceType = deviceType;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getPassword() {
        return password;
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

}
