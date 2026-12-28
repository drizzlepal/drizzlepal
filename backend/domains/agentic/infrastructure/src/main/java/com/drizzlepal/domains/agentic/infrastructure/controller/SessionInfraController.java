package com.drizzlepal.domains.agentic.infrastructure.controller;

import com.drizzlepal.domains.agentic.application.dto.MessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionDetailAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionAppDto;
import com.drizzlepal.domains.agentic.application.service.SessionAppService;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.CreateSessionInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.SendMessageInfraRequest;
import com.drizzlepal.domains.agentic.infrastructure.controller.request.UpdateSessionInfraRequest;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotBlank;

/** 会话管理控制器。 */
@Tag(name = "会话管理")
@RestController
@RequestMapping("/api/agentic/sessions")
public class SessionInfraController implements InfrastructureController {

    /** 会话应用服务。 */
    private final SessionAppService sessionAdminService;

    /** 令牌上下文提供器。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造会话管理控制器。
     */
    public SessionInfraController(SessionAppService sessionAdminService, TokenContextProvider tokenContextProvider) {
        this.sessionAdminService = sessionAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(
                () -> new com.drizzlepal.domains.common.application.exception.AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    /**
     * 创建会话。
     */
    @Operation(summary = "创建会话")
    @TraceLog
    @PostMapping
    @RequirePermission("api.agentic.sessions.create")
    public ResponseEntity<SessionAppDto> create(@Valid @RequestBody CreateSessionInfraRequest request) {

        SessionAppDto result = sessionAdminService
                .create(new com.drizzlepal.domains.agentic.application.dto.CreateSessionAppDto(request.getTitle(),
                        request.getProviderId(), request.getModel(), currentUserId()), currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 查询会话详情（含消息列表）。
     */
    @Operation(summary = "查询会话详情")
    @TraceLog
    @GetMapping("/{id}")
    @RequirePermission("api.agentic.sessions.detail")
    public ResponseEntity<SessionDetailAppDto> findById(@PathVariable @NotBlank String id) {

        SessionDetailAppDto result = sessionAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 分页查询会话列表。
     */
    @Operation(summary = "分页查询会话列表")
    @TraceLog
    @GetMapping
    @RequirePermission("api.agentic.sessions.page")
    public ResponseEntity<com.drizzlepal.domains.agentic.application.dto.SessionPageAppDto> page(
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {

        com.drizzlepal.domains.agentic.application.dto.SessionPageAppDto result = sessionAdminService
                .pageByUserId(currentUserId(), page, size, status);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新会话标题/模型。
     */
    @Operation(summary = "更新会话")
    @TraceLog
    @PutMapping("/{id}")
    @RequirePermission("api.agentic.sessions.update")
    public ResponseEntity<SessionAppDto> update(@PathVariable @NotBlank String id,
            @Valid @RequestBody UpdateSessionInfraRequest request) {

        SessionAppDto result = sessionAdminService
                .update(new com.drizzlepal.domains.agentic.application.dto.UpdateSessionAppDto(id, request.getTitle(),
                        request.getModel()), currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 归档会话。
     */
    @Operation(summary = "归档会话")
    @TraceLog
    @PutMapping("/{id}/archive")
    @RequirePermission("api.agentic.sessions.archive")
    public ResponseEntity<Void> archive(@PathVariable @NotBlank String id) {

        sessionAdminService.archive(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 恢复归档会话。
     */
    @Operation(summary = "恢复归档会话")
    @TraceLog
    @PutMapping("/{id}/restore")
    @RequirePermission("api.agentic.sessions.restore")
    public ResponseEntity<Void> restore(@PathVariable @NotBlank String id) {

        sessionAdminService.restore(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 删除会话（软删除）。
     */
    @Operation(summary = "删除会话")
    @TraceLog
    @DeleteMapping("/{id}")
    @RequirePermission("api.agentic.sessions.delete")
    public ResponseEntity<Void> delete(@PathVariable @NotBlank String id) {

        sessionAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 发送消息（用户消息 + 自动触发助手回复占位）。
     */
    @Operation(summary = "发送消息")
    @TraceLog
    @PostMapping("/{id}/messages")
    @RequirePermission("api.agentic.sessions.send-message")
    public ResponseEntity<MessageAppDto> sendMessage(@PathVariable @NotBlank String id,
            @Valid @RequestBody SendMessageInfraRequest request) {

        MessageAppDto result = sessionAdminService
                .sendMessage(
                        new com.drizzlepal.domains.agentic.application.dto.SendMessageAppDto(id,
                                request.getProviderId(), request.getModel(), request.getContent(), currentUserId()),
                        currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 获取会话消息列表（分页）。
     */
    @Operation(summary = "获取会话消息列表")
    @TraceLog
    @GetMapping("/{id}/messages")
    @RequirePermission("api.agentic.sessions.messages")
    public ResponseEntity<com.drizzlepal.domains.agentic.application.dto.MessagePageAppDto> getMessages(
            @PathVariable @NotBlank String id, @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {

        com.drizzlepal.domains.agentic.application.dto.MessagePageAppDto result = sessionAdminService.getMessages(id,
                currentUserId(), page, size);
        return ResponseEntity.ok(result);
    }
}
