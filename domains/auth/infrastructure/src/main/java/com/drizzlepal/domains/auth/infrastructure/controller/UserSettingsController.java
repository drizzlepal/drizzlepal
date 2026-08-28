package com.drizzlepal.domains.auth.infrastructure.controller;

import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.service.SettingService;
import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.EffectiveSettingResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingValueRequest;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "用户设置")
@RestController
public class UserSettingsController extends AbstractInfrastructureController {

    private final SettingService settingService;

    private final TokenContextProvider tokenContextProvider;

    private final ObjectMapper objectMapper;

    public UserSettingsController(SettingService settingService, TokenContextProvider tokenContextProvider,
            ObjectMapper objectMapper) {
        this.settingService = settingService;
        this.tokenContextProvider = tokenContextProvider;
        this.objectMapper = objectMapper;
    }

    @Operation(summary = "查询当前生效设置")
    @GetMapping("/api/settings/{key}/effective")
    public ResponseEntity<EffectiveSettingResponse> getEffectiveSettings(@PathVariable String key) {
        String userId = tokenContextProvider.getUserId().orElse(null);
        LogUtils.interfaceLog("接口调用 GET /api/settings/{key}/effective key={} userId={}", key, userId);
        EffectiveSettingResult result = settingService.getEffectiveSetting(key, userId);
        return ResponseEntity.ok(new EffectiveSettingResponse(result.getKey(), readJson(result.getValueJson())));
    }

    @Operation(summary = "查询当前用户全部生效设置")
    @GetMapping("/api/settings/effective")
    public ResponseEntity<EffectiveSettingResponse> getAllEffectiveSettings() {
        String userId = tokenContextProvider.getUserId().orElse(null);
        LogUtils.interfaceLog("接口调用 GET /api/settings/effective userId={}", userId);
        EffectiveSettingsResult result = settingService.getEffectiveSettings(userId);
        EffectiveSettingResponse response = new EffectiveSettingResponse();
        response.setSettings(toJsonMap(result.getSettings()));
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "查询当前用户设置")
    @GetMapping("/api/users/me/settings/{key}")
    public ResponseEntity<SettingResponse> getCurrentUserSettings(@PathVariable String key) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/users/me/settings/{key} key={} userId={}", key, userId);
        return ResponseEntity.ok(toResponse(settingService.getCurrentUserSetting(key, userId), objectMapper));
    }

    @Operation(summary = "更新当前用户设置")
    @PutMapping("/api/users/me/settings/{key}")
    public ResponseEntity<SettingResponse> updateCurrentUserSettings(@PathVariable String key,
            @RequestBody SettingValueRequest request) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 PUT /api/users/me/settings/{key} key={} userId={}", key, userId);
        SettingResult result = settingService
                .updateCurrentUserSetting(new UpdateSettingCommand(key, writeJson(request.getValue())), userId);
        return ResponseEntity.ok(toResponse(result, objectMapper));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    public static SettingResponse toResponse(SettingResult result, ObjectMapper objectMapper) {
        return new SettingResponse(result.getKey(), result.getScopeType(), result.getScopeId(),
                readJson(objectMapper, result.getValueJson()), result.getCreatedBy(), result.getUpdatedBy(),
                result.getCreatedAt(), result.getUpdatedAt());
    }

    private String writeJson(JsonNode value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("设置值序列化失败", e);
        }
    }

    private JsonNode readJson(String valueJson) {
        return readJson(objectMapper, valueJson);
    }

    private Map<String, JsonNode> toJsonMap(Map<String, String> settings) {
        Map<String, JsonNode> result = new LinkedHashMap<>();
        settings.forEach((key, value) -> result.put(key, readJson(value)));
        return result;
    }

    private static JsonNode readJson(ObjectMapper objectMapper, String valueJson) {
        if (valueJson == null || valueJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(valueJson);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("设置值反序列化失败", e);
        }
    }

}
