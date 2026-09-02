package com.drizzlepal.domains.auth.infrastructure.controller.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.application.admin.result.SettingResult;
import com.drizzlepal.domains.auth.domain.model.enums.SettingType;

/** 设置项管理响应。 */
public record SettingResponse(String id, String code, String name, String description, SettingType settingType,
        String options, String placeholder, boolean required, int sort, List<String> tagIds, String createdBy,
        String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static SettingResponse from(SettingResult result) {
        return new SettingResponse(result.id(), result.code(), result.name(), result.description(),
                result.settingType(), result.options(), result.placeholder(), result.required(), result.sort(),
                result.tagIds(), result.createdBy(), result.updatedBy(), result.createdAt(), result.updatedAt());
    }

}
