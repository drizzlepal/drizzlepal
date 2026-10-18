package com.drizzlepal.domains.auth.infrastructure.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.service.SettingValueService;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingValueDto;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingValueRequest;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 设置值接口（当前用户个人设置 + 生效设置）。 */
@Tag(name = "设置值")
@RestController
@RequestMapping("/api")
public class SettingValueController extends AbstractInfrastructureController {

    private final SettingValueService settingValueService;

    private final TokenContextProvider tokenContextProvider;

    private final ObjectMapper objectMapper;

    /**
     * 构造 设置值控制器。
     *
     * @param settingValueService
     *        设置值服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     * @param objectMapper
     *        JSON 对象映射器
     */
    public SettingValueController(SettingValueService settingValueService, TokenContextProvider tokenContextProvider,
            ObjectMapper objectMapper) {
        this.settingValueService = settingValueService;
        this.tokenContextProvider = tokenContextProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取当前用户个人设置值。
     *
     * @param key
     *        设置项键
     * @return 设置值
     */
    @Operation(summary = "获取当前用户个人设置值")
    @GetMapping("/users/me/settings/{key}")
    public ResponseEntity<SettingValueDto> getMySetting(@PathVariable String key) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/users/me/settings/{} userId={}", key, userId);
        SettingResult result = settingValueService.getUserSetting(key, userId);
        return ResponseEntity.ok(SettingValueDto.from(result, parse(result.valueJson())));
    }

    /**
     * 更新当前用户个人设置值。
     *
     * @param key
     *        设置项键
     * @param request
     *        设置值请求
     * @return 更新后的设置值
     */
    @Operation(summary = "更新当前用户个人设置值")
    @AuditLog(module = "auth-setting", action = "update", targetType = "setting")
    @PutMapping("/users/me/settings/{key}")
    public ResponseEntity<SettingValueDto> updateMySetting(@PathVariable String key,
            @RequestBody SettingValueRequest request) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 PUT /api/users/me/settings/{} userId={}", key, userId);
        String valueJson = request.value() == null ? "{}" : request.value().toString();
        SettingResult result = settingValueService.updateUserSetting(key, valueJson, userId);
        return ResponseEntity.ok(SettingValueDto.from(result, parse(valueJson)));
    }

    /**
     * 获取生效设置值（系统 + 用户合并）。
     *
     * @param key
     *        设置项键
     * @return 生效设置值
     */
    @Operation(summary = "获取生效设置值（系统 + 用户合并）")
    @GetMapping("/settings/{key}/effective")
    public ResponseEntity<Map<String, Object>> getEffectiveSetting(@PathVariable String key) {
        String userId = tokenContextProvider.getUserId().orElse(null);
        LogUtils.interfaceLog("接口调用 GET /api/settings/{}/effective userId={}", key, userId);
        EffectiveSettingResult result = settingValueService.getEffectiveSetting(key, userId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("key", result.key());
        body.put("value", parse(result.valueJson()));
        return ResponseEntity.ok(body);
    }

    /**
     * 获取所有生效设置值。
     *
     * @return 生效设置值集合
     */
    @Operation(summary = "获取所有生效设置值")
    @GetMapping("/settings/effective")
    public ResponseEntity<Map<String, Object>> getEffectiveSettings() {
        String userId = tokenContextProvider.getUserId().orElse(null);
        LogUtils.interfaceLog("接口调用 GET /api/settings/effective userId={}", userId);
        EffectiveSettingsResult result = settingValueService.getEffectiveSettings(userId);
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : result.settings().entrySet()) {
            values.put(entry.getKey(), parse(entry.getValue()));
        }
        return ResponseEntity.ok(values);
    }

    private Object parse(String valueJson) {
        if (valueJson == null || valueJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(valueJson, Object.class);
        } catch (Exception e) {
            return valueJson;
        }
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}