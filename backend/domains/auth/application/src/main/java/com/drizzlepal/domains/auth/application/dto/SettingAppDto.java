package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 设置值查询结果。 */
public record SettingAppDto(String id, String code, String name, String description, SettingTypeDomainEnum settingType,
        String options, String placeholder, boolean required, int sort, java.util.List<String> tagIds, String createdBy,
        String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt,
        String valueJson) implements ApplicationDto {
    // 纯数据载体，无额外行为
}
