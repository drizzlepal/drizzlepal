package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.application.dto.SettingResult;

/** 设置值响应。 */
public record SettingValueResponse(String key, String scopeType, String scopeId, String valueJson, String createdBy,
        String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static SettingValueResponse from(SettingResult result) {
        return new SettingValueResponse(result.code(), null, null, null, result.createdBy(), result.updatedBy(),
                result.createdAt(), result.updatedAt());
    }

}
