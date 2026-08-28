package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.admin.SystemSettingAdminService;
import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.infrastructure.controller.UserSettingsController;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.dto.SettingValueRequest;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "系统设置管理")
@RestController
@RequestMapping("/api/admin/system-settings")
public class SystemSettingsAdminController extends AbstractInfrastructureController {

    private final SystemSettingAdminService systemSettingAdminService;

    private final TokenContextProvider tokenContextProvider;

    private final ObjectMapper objectMapper;

    public SystemSettingsAdminController(SystemSettingAdminService systemSettingAdminService,
            TokenContextProvider tokenContextProvider, ObjectMapper objectMapper) {
        this.systemSettingAdminService = systemSettingAdminService;
        this.tokenContextProvider = tokenContextProvider;
        this.objectMapper = objectMapper;
    }

    @Operation(summary = "查询系统设置")
    @GetMapping("/{key}")
    public ResponseEntity<SettingResponse> getSystemSettings(@PathVariable String key) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/admin/system-settings/{key} key={} operatorId={}", key, userId);
        SettingResult result = systemSettingAdminService.getSystemSetting(key, userId);
        return ResponseEntity.ok(UserSettingsController.toResponse(result, objectMapper));
    }

    @Operation(summary = "更新系统设置")
    @PutMapping("/{key}")
    public ResponseEntity<SettingResponse> updateSystemSettings(@PathVariable String key,
            @RequestBody SettingValueRequest request) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 PUT /api/admin/system-settings/{key} key={} operatorId={}", key, userId);
        SettingResult result = systemSettingAdminService
                .updateSystemSetting(new UpdateSettingCommand(key, writeJson(request.getValue())), userId);
        return ResponseEntity.ok(UserSettingsController.toResponse(result, objectMapper));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private String writeJson(JsonNode value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("设置值序列化失败", e);
        }
    }

}
