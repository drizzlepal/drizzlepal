package com.drizzlepal.domains.auth.infrastructure.controller.dto;

import java.util.List;

/** 更新设置项标签请求。 */
public record UpdateSettingTagsRequest(List<String> tagIds) { }
