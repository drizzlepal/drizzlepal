package com.drizzlepal.domains.agentic.infrastructure.controller.admin;

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.agentic.application.admin.SessionAdminService;
import com.drizzlepal.domains.agentic.application.admin.result.MessageResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionDetailResult;
import com.drizzlepal.domains.agentic.application.admin.result.SessionResult;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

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
public class SessionController extends AbstractInfrastructureController {

    private final SessionAdminService sessionAdminService;
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造会话管理控制器。
     */
    public SessionController(SessionAdminService sessionAdminService,
                             TokenContextProvider tokenContextProvider) {
        this.sessionAdminService = sessionAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(
                () -> new com.drizzlepal.domains.common.application.exception.AccessDeniedException(
                        "当前用户不存在或访问令牌无效"));
    }

    /**
     * 创建会话。
     */
    @Operation(summary = "创建会话")
    @AuditLog(module = "agentic-session", action = "create", targetType = "session")
    @PostMapping
    public ResponseEntity<SessionResult> create(@Valid @RequestBody CreateSessionRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/agentic/sessions create title={}", request.getTitle());
        SessionResult result = sessionAdminService.create(
                new com.drizzlepal.domains.agentic.application.admin.command.CreateSessionCommand(
                        request.getTitle(),
                        request.getProviderId(),
                        request.getModel(),
                        currentUserId()
                ),
                currentUserId()
        );
        return ResponseEntity.ok(result);
    }

    /**
     * 查询会话详情（含消息列表）。
     */
    @Operation(summary = "查询会话详情")
    @GetMapping("/{id}")
    public ResponseEntity<SessionDetailResult> findById(@PathVariable @NotBlank String id) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/sessions/{id} findById id={}", id);
        SessionDetailResult result = sessionAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(result);
    }

    /**
     * 分页查询会话列表。
     */
    @Operation(summary = "分页查询会话列表")
    @GetMapping
    public ResponseEntity<com.drizzlepal.domains.agentic.application.admin.result.SessionPageResult> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/sessions page={} size={} status={}", page, size, status);
        com.drizzlepal.domains.agentic.application.admin.result.SessionPageResult result =
                sessionAdminService.pageByUserId(currentUserId(), page, size, status);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新会话标题/模型。
     */
    @Operation(summary = "更新会话")
    @AuditLog(module = "agentic-session", action = "update", targetType = "session")
    @PutMapping("/{id}")
    public ResponseEntity<SessionResult> update(@PathVariable @NotBlank String id,
                                                @Valid @RequestBody UpdateSessionRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/agentic/sessions/{id} update id={}", id);
        SessionResult result = sessionAdminService.update(
                new com.drizzlepal.domains.agentic.application.admin.command.UpdateSessionCommand(
                        id,
                        request.getTitle(),
                        request.getModel()
                ),
                currentUserId()
        );
        return ResponseEntity.ok(result);
    }

    /**
     * 归档会话。
     */
    @Operation(summary = "归档会话")
    @AuditLog(module = "agentic-session", action = "archive", targetType = "session")
    @PutMapping("/{id}/archive")
    public ResponseEntity<Void> archive(@PathVariable @NotBlank String id) {
        LogUtils.interfaceLog("接口调用 PUT /api/agentic/sessions/{id}/archive archive id={}", id);
        sessionAdminService.archive(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 恢复归档会话。
     */
    @Operation(summary = "恢复归档会话")
    @AuditLog(module = "agentic-session", action = "restore", targetType = "session")
    @PutMapping("/{id}/restore")
    public ResponseEntity<Void> restore(@PathVariable @NotBlank String id) {
        LogUtils.interfaceLog("接口调用 PUT /api/agentic/sessions/{id}/restore restore id={}", id);
        sessionAdminService.restore(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 删除会话（软删除）。
     */
    @Operation(summary = "删除会话")
    @AuditLog(module = "agentic-session", action = "delete", targetType = "session")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @NotBlank String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/agentic/sessions/{id} delete id={}", id);
        sessionAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 发送消息（用户消息 + 自动触发助手回复占位）。
     */
    @Operation(summary = "发送消息")
    @AuditLog(module = "agentic-session", action = "sendMessage", targetType = "session")
    @PostMapping("/{id}/messages")
    public ResponseEntity<MessageResult> sendMessage(@PathVariable @NotBlank String id,
                                                     @Valid @RequestBody SendMessageRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/agentic/sessions/{id}/messages sendMessage id={}", id);
        MessageResult result = sessionAdminService.sendMessage(
                new com.drizzlepal.domains.agentic.application.admin.command.SendMessageCommand(
                        id,
                        request.getProviderId(),
                        request.getModel(),
                        request.getContent(),
                        currentUserId()
                ),
                currentUserId()
        );
        return ResponseEntity.ok(result);
    }

    /**
     * 获取会话消息列表（分页）。
     */
    @Operation(summary = "获取会话消息列表")
    @GetMapping("/{id}/messages")
    public ResponseEntity<com.drizzlepal.domains.agentic.application.admin.result.MessagePageResult> getMessages(
            @PathVariable @NotBlank String id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size) {
        LogUtils.interfaceLog("接口调用 GET /api/agentic/sessions/{id}/messages page={} size={}", id, page, size);
        com.drizzlepal.domains.agentic.application.admin.result.MessagePageResult result =
                sessionAdminService.getMessages(id, currentUserId(), page, size);
        return ResponseEntity.ok(result);
    }
}
