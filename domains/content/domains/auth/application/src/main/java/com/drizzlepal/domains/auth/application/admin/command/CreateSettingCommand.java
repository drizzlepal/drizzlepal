package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.auth.domain.model.enums.SettingType;

/** 创建设置项命令。 */
public record CreateSettingCommand(String code, String name, String description, SettingType settingType,
        String options, String placeholder, boolean required, int sort) {
    // 纯数据载体，无额外行为
}
