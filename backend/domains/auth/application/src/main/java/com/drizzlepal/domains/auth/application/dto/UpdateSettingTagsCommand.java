package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

/** 更新设置项标签命令。 */
public record UpdateSettingTagsCommand(String settingId, List<String> tagIds) {}
