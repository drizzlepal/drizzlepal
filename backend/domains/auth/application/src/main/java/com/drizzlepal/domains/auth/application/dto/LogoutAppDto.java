package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class LogoutAppDto implements ApplicationDto {

    /**
     * 会话ID
     */
    private final String sessionId;

    public LogoutAppDto(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

}
