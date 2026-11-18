package com.drizzlepal.domains.auth.infrastructure.controller;

import com.drizzlepal.commons.logging.annotation.TraceLog;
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

/**
 * 用户级设置值管理接口（用户管理页维护）。
 *
 * <p>
 * 用于管理员给指定用户配置个人级设置项，例如「登录 IP 白名单」：
 * 该配置只对该用户生效，且与系统级设置共同构成登录准入的双层校验。
 * </p>
 */
@Tag(name = "用户设置管理")
@RestController
@RequestMapping("/api/admin/user-settings")
public class UserSettingAdminInfraController implements InfrastructureController {

    /** 设置值应用服务。 */
    private final SettingValueAppService settingValueService;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 授权校验应用服务。 */
    private final AuthorizationAppService authorizationService;

    /** JSON 对象映射器。 */
    private final ObjectMapper objectMapper;

    /**
     * 构造用户设置管理控制器。
     *
     * @param settingValueService  设置值服务
     * @param tokenContextProvider 令牌上下文提供者
     * @param authorizationService 授权服务
     * @param objectMapper         JSON 对象映射器
     */
    public UserSettingAdminInfraController(SettingValueAppService settingValueService,
            TokenContextProvider tokenContextProvider, AuthorizationAppService authorizationService,
            ObjectMapper objectMapper) {
        this.settingValueService = settingValueService;
        this.tokenContextProvider = tokenContextProvider;
        this.authorizationService = authorizationService;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取指定用户的个人级设置值。
     *
     * @param userId 用户 ID
     * @param key    设置项键
     * @return 用户级设置值（未设置时返回空值）
     */
    @Operation(summary = "获取用户级设置值")
    @TraceLog
    @GetMapping("/{userId}/{key}")
    public ResponseEntity<SettingValueDto> get(@PathVariable String userId, @PathVariable String key) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.detail");

        SettingAppDto result = settingValueService.getUserSetting(key, userId);
        return ResponseEntity.ok(SettingValueDto.from(result, parse(result.getValueJson())));
    }

    /**
     * 更新指定用户的个人级设置值。
     *
     * @param userId  用户 ID
     * @param key     设置项键
     * @param request 更新请求
     * @return 更新后的用户级设置值
     */
    @Operation(summary = "更新用户级设置值")
    @TraceLog
    @PutMapping("/{userId}/{key}")
    public ResponseEntity<SettingValueDto> update(@PathVariable String userId, @PathVariable String key,
            @RequestBody SettingValueInfraRequest request) {
        String operatorId = currentOperatorId();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.users.update");

        String valueJson = request.getValue() == null ? "{}" : request.getValue().toString();
        SettingAppDto result = settingValueService.updateUserSetting(key, valueJson, userId);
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
        return tokenContextProvider.getUserId()
                .orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
