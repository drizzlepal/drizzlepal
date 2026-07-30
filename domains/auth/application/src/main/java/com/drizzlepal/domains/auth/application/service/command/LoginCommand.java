package com.drizzlepal.domains.auth.application.service.command;

public class LoginCommand {

    private final String username;

    private final String password;

    private final String deviceType;

    private final String deviceId;

    private final String clientIp;

    private final String userAgent;

    public LoginCommand(String username, String password, String deviceType, String deviceId, String clientIp,
            String userAgent) {
        this.username = username;
        this.password = password;
        this.deviceType = deviceType;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
    }

    public String getUsername() {
        return username;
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
