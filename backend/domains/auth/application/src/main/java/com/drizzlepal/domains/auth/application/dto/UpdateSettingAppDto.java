package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.enums.SettingType;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新设置项命令。 */
public record UpdateSettingAppDto(String id, String name, String description, SettingType settingType, String options,
        String placeholder, boolean required, int sort)  implements ApplicationDto{
    // 纯数据载体，无额外行为
}
