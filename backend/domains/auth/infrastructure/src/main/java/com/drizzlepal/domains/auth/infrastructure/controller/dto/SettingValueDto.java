package com.drizzlepal.domains.auth.infrastructure.controller.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.application.service.result.SettingResult;

/** 设置值响应（value 为已解析的 JSON 值）。 */
public record SettingValueDto(String key, Object value, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static SettingValueDto from(SettingResult result, Object parsedValue) {
        return new SettingValueDto(result.code(), parsedValue, result.createdAt(), result.updatedAt());
    }

}