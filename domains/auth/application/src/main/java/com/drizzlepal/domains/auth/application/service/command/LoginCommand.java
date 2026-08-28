package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class LoginCommand extends AbstractApplicationCommand {

    private final String identifier;

    private final String password;

    private final String deviceType;

    private final String deviceId;

    private final String clientIp;

    private final String userAgent;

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
