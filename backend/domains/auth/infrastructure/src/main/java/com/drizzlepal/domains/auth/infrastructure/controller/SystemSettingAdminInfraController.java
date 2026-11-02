package com.drizzlepal.domains.auth.infrastructure.controller;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.SettingValueAppService;
import com.drizzlepal.domains.auth.infrastructure.controller.request.SettingValueInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.SettingValueDto;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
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

/** 系统级设置值管理接口。 */
@Tag(name = "系统设置管理")
@RestController
@RequestMapping("/api/admin/system-settings")
public class SystemSettingAdminInfraController implements InfrastructureController {

    private final SettingValueAppService settingValueService;

    private final TokenContextProvider tokenContextProvider;

    private final AuthorizationAppService authorizationService;

    private final ObjectMapper objectMapper;

    /**
     * 构造 系统设置管理控制器。
     *
     * @param settingValueService
     *        设置值服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     * @param authorizationService
     *        授权服务
     * @param objectMapper
     *        JSON 对象映射器
     */
    public SystemSettingAdminInfraController(SettingValueAppService settingValueService,
            TokenContextProvider tokenContextProvider, AuthorizationAppService authorizationService,
            ObjectMapper objectMapper) {
        this.settingValueService = settingValueService;
        this.tokenContextProvider = tokenContextProvider;
        this.authorizationService = authorizationService;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取系统级设置值。
     *
     * @param key
     *        设置项键
     * @return 系统级设置值
     */
    @Operation(summary = "获取系统级设置值")
    @AuditLog(module = "auth-setting", action = "detail", targetType = "setting")
    @GetMapping("/{key}")
    public ResponseEntity<SettingValueDto> get(@PathVariable String key) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.system-settings.detail");
        LogUtils.interfaceLog("接口调用 GET /api/admin/system-settings/{} operatorId={}", key, operatorId);
        SettingAppDto result = settingValueService.getSystemSetting(key);
        return ResponseEntity.ok(SettingValueDto.from(result, parse(result.valueJson())));
    }

    /**
     * 更新系统级设置值。
     *
     * @param key
     *        设置项键
     * @param request
     *        更新请求
     * @return 更新后的系统级设置值
     */
    @Operation(summary = "更新系统级设置值")
    @AuditLog(module = "auth-setting", action = "update", targetType = "setting")
    @PutMapping("/{key}")
    public ResponseEntity<SettingValueDto> update(@PathVariable String key,
            @RequestBody SettingValueInfraRequest request) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.system-settings.update");
        LogUtils.interfaceLog("接口调用 PUT /api/admin/system-settings/{} operatorId={}", key, operatorId);
        String valueJson = request.value() == null ? "{}" : request.value().toString();
        SettingAppDto result = settingValueService.updateSystemSetting(key, valueJson, operatorId);
        return ResponseEntity.ok(SettingValueDto.from(result, parse(valueJson)));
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

    private String currentOperatorId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}