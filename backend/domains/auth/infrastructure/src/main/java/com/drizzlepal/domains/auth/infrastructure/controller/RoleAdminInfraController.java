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

import com.drizzlepal.domains.auth.application.service.RoleAppService;
import com.drizzlepal.domains.auth.application.dto.CreateRoleAppDto;
import com.drizzlepal.domains.auth.application.dto.RoleAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateRoleAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.request.RoleCreateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.RoleUpdateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.RolePageInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.RoleInfraResult;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "角色管理")
@RestController
@RequestMapping("/api/admin/roles")
public class RoleAdminInfraController implements InfrastructureController {

    /** 角色管理应用服务。 */
    private final RoleAppService roleAdminService;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造RoleAdminInfraController。 */
    public RoleAdminInfraController(RoleAppService roleAdminService, TokenContextProvider tokenContextProvider) {
        this.roleAdminService = roleAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建角色。
     *
     * @param request 创建请求
     * @return 创建后的角色
     */
    @Operation(summary = "创建角色")
    @TraceLog
    @PostMapping
    @RequirePermission("api.admin.roles.create")
    public ResponseEntity<RoleInfraResult> create(@Valid @RequestBody RoleCreateInfraRequest request) {

        RoleAppDto result = roleAdminService.create(
                new CreateRoleAppDto(request.getId(), request.getName(), request.getPermissionIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新角色。
     *
     * @param id      角色编码
     * @param request 更新请求
     * @return 更新后的角色
     */
    @Operation(summary = "更新角色")
    @TraceLog
    @PutMapping("/{id}")
    @RequirePermission("api.admin.roles.update")
    public ResponseEntity<RoleInfraResult> update(@PathVariable String id,
            @Valid @RequestBody RoleUpdateInfraRequest request) {

        RoleAppDto result = roleAdminService
                .update(new UpdateRoleAppDto(id, request.getName(), request.getPermissionIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询角色详情。
     *
     * @param id 角色编码
     * @return 角色详情
     */
    @Operation(summary = "查询角色详情")
    @TraceLog
    @GetMapping("/{id}")
    @RequirePermission("api.admin.roles.detail")
    public ResponseEntity<RoleInfraResult> findById(@PathVariable String id) {

        RoleAppDto result = roleAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询所有角色。
     *
     * @return 角色列表
     */
    @Operation(summary = "查询所有角色")
    @TraceLog
    @GetMapping("/all")
    @RequirePermission("api.admin.roles.all")
    public ResponseEntity<List<RoleInfraResult>> findAll() {

        List<RoleAppDto> results = roleAdminService.findAll(currentUserId());
        return ResponseEntity.ok(results.stream().map(RoleAdminInfraController::toResponse).toList());
    }

    /**
     * 分页查询角色。
     *
     * @param page    当前页码
     * @param size    每页大小
     * @param keyword 名称关键字
     * @return 角色分页结果
     */
    @Operation(summary = "分页查询角色")
    @TraceLog
    @GetMapping
    @RequirePermission("api.admin.roles.page")
    public ResponseEntity<RolePageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {

        PageResult<RoleAppDto> resultPage = roleAdminService.page(new Pageable(page, size), keyword, currentUserId());
        List<RoleInfraResult> records = resultPage.getRecords().stream().map(RoleAdminInfraController::toResponse)
                .toList();
        return ResponseEntity.ok(
                new RolePageInfraResult(records, resultPage.getTotal(), resultPage.getPage(), resultPage.getSize()));
    }

    /**
     * 删除角色。
     *
     * @param id 角色编码
     * @return 无内容响应
     */
    @Operation(summary = "删除角色")
    @TraceLog
    @DeleteMapping("/{id}")
    @RequirePermission("api.admin.roles.delete")
    public ResponseEntity<Void> delete(@PathVariable String id) {

        roleAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }
    /** 启用。 */

    @Operation(summary = "启用角色")
    @TraceLog
    @PostMapping("/{id}/activate")
    @RequirePermission("api.admin.roles.update")
    public ResponseEntity<RoleInfraResult> activate(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(roleAdminService.activate(id, currentUserId())));
    }
    /** 禁用。 */

    @Operation(summary = "停用角色")
    @TraceLog
    @PostMapping("/{id}/deactivate")
    @RequirePermission("api.admin.roles.update")
    public ResponseEntity<RoleInfraResult> deactivate(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(roleAdminService.deactivate(id, currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static RoleInfraResult toResponse(RoleAppDto result) {
        return new RoleInfraResult(result.getId(), result.getName(), result.getStatus(), result.getPermissionIds(),
                result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt(),
                result.isBuiltIn());
    }

}
