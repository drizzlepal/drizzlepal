package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class LogoutAppDto implements ApplicationDto {

    /**
     * 会话ID
     */
    private final String sessionId;

    /** 构造登出命令。 */
    public LogoutAppDto(String sessionId) {
        this.sessionId = sessionId;
    }

    /** 获取会话ID。 */
    public String getSessionId() {
        return sessionId;
    }

}
