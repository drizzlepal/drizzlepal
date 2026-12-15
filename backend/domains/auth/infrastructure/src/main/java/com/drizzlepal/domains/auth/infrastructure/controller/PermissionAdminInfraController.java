package com.drizzlepal.domains.auth.infrastructure.controller;

import java.util.List;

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

import com.drizzlepal.domains.auth.application.service.PermissionAppService;
import com.drizzlepal.domains.auth.application.dto.CreatePermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.PermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdatePermissionAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.request.PermissionCreateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.PermissionUpdateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.PermissionPageInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.PermissionInfraResult;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "权限管理")
@RestController
@RequestMapping("/api/admin/permissions")
public class PermissionAdminInfraController implements InfrastructureController {

    /** 权限管理应用服务。 */
    private final PermissionAppService permissionAdminService;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造PermissionAdminInfraController。 */
    public PermissionAdminInfraController(PermissionAppService permissionAdminService,
            TokenContextProvider tokenContextProvider) {
        this.permissionAdminService = permissionAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建权限。
     *
     * @param request 创建请求
     * @return 创建后的权限
     */
    @Operation(summary = "创建权限")
    @TraceLog
    @PostMapping
    @RequirePermission("api.admin.permissions.create")
    public ResponseEntity<PermissionInfraResult> create(@Valid @RequestBody PermissionCreateInfraRequest request) {

        PermissionAppDto result = permissionAdminService.create(
                new CreatePermissionAppDto(request.getId(), request.getName(), request.getResourceIds()),
                currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新权限。
     *
     * @param id      权限编码
     * @param request 更新请求
     * @return 更新后的权限
     */
    @Operation(summary = "更新权限")
    @TraceLog
    @PutMapping("/{id}")
    @RequirePermission("api.admin.permissions.update")
    public ResponseEntity<PermissionInfraResult> update(@PathVariable String id,
            @Valid @RequestBody PermissionUpdateInfraRequest request) {

        PermissionAppDto result = permissionAdminService
                .update(new UpdatePermissionAppDto(id, request.getName(), request.getResourceIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询权限详情。
     *
     * @param id 权限编码
     * @return 权限详情
     */
    @Operation(summary = "查询权限详情")
    @TraceLog
    @GetMapping("/{id}")
    @RequirePermission("api.admin.permissions.detail")
    public ResponseEntity<PermissionInfraResult> findById(@PathVariable String id) {

        PermissionAppDto result = permissionAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询所有权限。
     *
     * @return 权限列表
     */
    @Operation(summary = "查询所有权限")
    @TraceLog
    @GetMapping("/all")
    @RequirePermission("api.admin.permissions.all")
    public ResponseEntity<List<PermissionInfraResult>> findAll() {

        List<PermissionAppDto> results = permissionAdminService.findAll(currentUserId());
        return ResponseEntity.ok(results.stream().map(PermissionAdminInfraController::toResponse).toList());
    }

    /**
     * 分页查询权限。
     *
     * @param page    当前页码
     * @param size    每页大小
     * @param keyword 名称关键字
     * @return 权限分页结果
     */
    @Operation(summary = "分页查询权限")
    @TraceLog
    @GetMapping
    @RequirePermission("api.admin.permissions.page")
    public ResponseEntity<PermissionPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {

        PageResult<PermissionAppDto> resultPage = permissionAdminService.page(new Pageable(page, size), keyword,
                currentUserId());
        List<PermissionInfraResult> records = resultPage.getRecords().stream()
                .map(PermissionAdminInfraController::toResponse).toList();
        return ResponseEntity.ok(new PermissionPageInfraResult(records, resultPage.getTotal(), resultPage.getPage(),
                resultPage.getSize()));
    }

    /**
     * 删除权限。
     *
     * @param id 权限编码
     * @return 无内容响应
     */
    @Operation(summary = "删除权限")
    @TraceLog
    @DeleteMapping("/{id}")
    @RequirePermission("api.admin.permissions.delete")
    public ResponseEntity<Void> delete(@PathVariable String id) {

        permissionAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static PermissionInfraResult toResponse(PermissionAppDto result) {
        return new PermissionInfraResult(result.getId(), result.getName(), result.getResourceIds(),
                result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt(),
                result.isBuiltIn());
    }

}
