package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建设置项命令。 */
public record CreateSettingAppDto(String code, String name, String description, SettingTypeDomainEnum settingType,
        String options, String placeholder, boolean required, int sort) implements ApplicationDto {
    // 纯数据载体，无额外行为
}
