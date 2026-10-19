package com.drizzlepal.domains.auth.application.admin.result;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.SettingType;

/** 设置项查询结果。 */
public record SettingResult(String id, String code, String name, String description, SettingType settingType,
        String options, String placeholder, boolean required, int sort, List<String> tagIds, String createdBy,
        String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {
    // 纯数据载体，无额外行为
}
