package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

/** 更新设置项标签请求。 */
public record UpdateSettingTagsInfraRequest(List<String> tagIds) implements InfrastructureRequest { }
