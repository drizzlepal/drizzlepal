package com.drizzlepal.domains.auth.application.service.command;

/** 更新设置值命令。 */
public record UpdateSettingCommand(String key, String valueJson) { }
