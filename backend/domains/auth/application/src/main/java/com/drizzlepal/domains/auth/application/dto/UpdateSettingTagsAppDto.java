package com.drizzlepal.domains.auth.application.dto;

import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新设置项标签命令。 */
public record UpdateSettingTagsAppDto(String settingId, List<String> tagIds) implements ApplicationDto { }
