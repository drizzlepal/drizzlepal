package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class LogoutAllAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String userId;

    public LogoutAllAppDto(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

}
