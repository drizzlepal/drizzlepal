package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class LogoutAllCommand implements ApplicationDto {

    private final String userId;

    public LogoutAllCommand(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

}
