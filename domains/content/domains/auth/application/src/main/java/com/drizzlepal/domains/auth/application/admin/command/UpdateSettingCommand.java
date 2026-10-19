package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.auth.domain.model.enums.SettingType;

/** 更新设置项命令。 */
public record UpdateSettingCommand(String id, String name, String description, SettingType settingType, String options,
        String placeholder, boolean required, int sort) {
    // 纯数据载体，无额外行为
}
