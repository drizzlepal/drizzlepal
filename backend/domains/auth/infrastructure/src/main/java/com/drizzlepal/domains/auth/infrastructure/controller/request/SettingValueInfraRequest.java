package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import com.fasterxml.jackson.databind.JsonNode;

/** 设置值请求。 */
public record SettingValueInfraRequest(JsonNode value) implements InfrastructureRequest { }
