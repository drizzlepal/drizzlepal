package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.fasterxml.jackson.databind.JsonNode;

/** 设置值请求。 */
public record SettingValueRequest(JsonNode value) {}
