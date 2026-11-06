package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import com.fasterxml.jackson.databind.JsonNode;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 设置值请求。 */
@Data
@AllArgsConstructor
public class SettingValueInfraRequest implements InfrastructureRequest {

    /**
     * 设置项值（JSON 结构）。
     */
    JsonNode value;

}
