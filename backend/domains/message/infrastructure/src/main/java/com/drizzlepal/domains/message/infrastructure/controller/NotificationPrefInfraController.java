package com.drizzlepal.domains.message.infrastructure.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.message.application.dto.NotificationPrefAppDto;
import com.drizzlepal.domains.message.application.service.NotificationPrefAppService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** 用户通知偏好 HTTP 控制器，前缀 {@code /api/message/settings}。 */
@Tag(name = "通知偏好")
@RestController
@RequestMapping("/api/message/settings")
public class NotificationPrefInfraController implements InfrastructureController {

    /** 通知偏好应用服务。 */
    private final NotificationPrefAppService prefService;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造通知偏好 HTTP 控制器。
     *
     * @param prefService        通知偏好应用服务
     * @param tokenContextProvider 令牌上下文提供者
     */
    public NotificationPrefInfraController(NotificationPrefAppService prefService,
            TokenContextProvider tokenContextProvider) {
        this.prefService = prefService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 查询我的通知偏好。
     *
     * @return 偏好列表
     */
    @Operation(summary = "查询我的通知偏好")
    @TraceLog
    @GetMapping("/prefs")
    public ResponseEntity<List<NotificationPrefAppDto>> getPrefs() {
        String userId = currentUserId();
        Map<String, Boolean> prefs = prefService.getPrefs(userId);
        return ResponseEntity.ok(prefService.toDtoList(userId, prefs));
    }

    /**
     * 更新我的通知偏好。
     *
     * @param prefs 偏好映射（类型 -> 是否启用）
     * @return 更新后的偏好列表
     */
    @Operation(summary = "更新我的通知偏好")
    @TraceLog
    @PutMapping("/prefs")
    public ResponseEntity<List<NotificationPrefAppDto>> setPrefs(@RequestBody Map<String, Boolean> prefs) {
        if (prefs == null || prefs.isEmpty()) {
            throw new AccessDeniedException("偏好设置不能为空");
        }
        String userId = currentUserId();
        prefService.setPrefs(userId, prefs);
        return ResponseEntity.ok(prefService.toDtoList(userId, prefService.getPrefs(userId)));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
