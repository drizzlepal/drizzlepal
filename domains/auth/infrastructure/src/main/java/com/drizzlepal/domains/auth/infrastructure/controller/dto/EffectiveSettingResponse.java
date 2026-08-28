package com.drizzlepal.domains.auth.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "当前生效设置")
public class EffectiveSettingResponse implements InfrastructureResponse {

    @Schema(description = "设置键")
    private String key;

    @Schema(description = "合并后的设置值 JSON")
    private JsonNode value;

    @Schema(description = "全部生效设置，仅在批量接口返回")
    private Map<String, JsonNode> settings;

    public EffectiveSettingResponse() {}

    public EffectiveSettingResponse(String key, JsonNode value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public JsonNode getValue() {
        return value;
    }

    public void setValue(JsonNode value) {
        this.value = value;
    }

    public Map<String, JsonNode> getSettings() {
        return settings;
    }

    public void setSettings(Map<String, JsonNode> settings) {
        this.settings = settings;
    }

}
