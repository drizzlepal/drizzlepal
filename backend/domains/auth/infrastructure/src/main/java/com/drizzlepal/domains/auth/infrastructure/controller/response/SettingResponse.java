package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;

/** 设置项管理响应。 */
public record SettingResponse(String id, String code, String name, String description,
        SettingTypeDomainEnum settingType, String options, String placeholder, boolean required, int sort,
        List<String> tagIds, String createdBy, String updatedBy, LocalDateTime createdAt,
        LocalDateTime updatedAt) implements InfrastructureResponse {

    /**
     * 由应用结果构造响应。
     *
     * @param result
     *        设置项应用结果
     * @return 设置项响应
     */
    public static SettingResponse from(SettingAppDto result) {
        return new SettingResponse(result.id(), result.code(), result.name(), result.description(),
                result.settingType(), result.options(), result.placeholder(), result.required(), result.sort(),
                result.tagIds(), result.createdBy(), result.updatedBy(), result.createdAt(), result.updatedAt());
    }

}
