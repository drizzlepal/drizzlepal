package com.drizzlepal.domains.auth.infrastructure.controller.admin;

import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;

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

import com.drizzlepal.domains.auth.application.admin.RoleAdminService;
import com.drizzlepal.domains.auth.application.admin.command.CreateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.result.RoleResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.RoleCreateRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.RolePageResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.RoleResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.RoleUpdateRequest;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "角色管理")
@RestController
@RequestMapping("/api/admin/roles")
public class RoleAdminController extends AbstractInfrastructureController {

    private final RoleAdminService roleAdminService;

    private final TokenContextProvider tokenContextProvider;

    public RoleAdminController(RoleAdminService roleAdminService, TokenContextProvider tokenContextProvider) {
        this.roleAdminService = roleAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建角色。
     *
     * @param request
     *        创建请求
     * @return 创建后的角色
     */
    @Operation(summary = "创建角色")
    @PostMapping
    public ResponseEntity<RoleResponse> create(@Valid @RequestBody RoleCreateRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/roles create name={}", request.getName());
        RoleResult result = roleAdminService.create(
                new CreateRoleCommand(request.getId(), request.getName(), request.getPermissionIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新角色。
     *
     * @param id
     *        角色编码
     * @param request
     *        更新请求
     * @return 更新后的角色
     */
    @Operation(summary = "更新角色")
    @PutMapping("/{id}")
    public ResponseEntity<RoleResponse> update(@PathVariable String id, @Valid @RequestBody RoleUpdateRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/roles/{id} update id={}", id);
        RoleResult result = roleAdminService
                .update(new UpdateRoleCommand(id, request.getName(), request.getPermissionIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询角色详情。
     *
     * @param id
     *        角色编码
     * @return 角色详情
     */
    @Operation(summary = "查询角色详情")
    @GetMapping("/{id}")
    public ResponseEntity<RoleResponse> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/roles/{id} findById id={}", id);
        RoleResult result = roleAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询所有角色。
     *
     * @return 角色列表
     */
    @Operation(summary = "查询所有角色")
    @GetMapping("/all")
    public ResponseEntity<List<RoleResponse>> findAll() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/roles/all findAll");
        List<RoleResult> results = roleAdminService.findAll(currentUserId());
        return ResponseEntity.ok(results.stream().map(RoleAdminController::toResponse).toList());
    }

    /**
     * 分页查询角色。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param keyword
     *        名称关键字
     * @return 角色分页结果
     */
    @Operation(summary = "分页查询角色")
    @GetMapping
    public ResponseEntity<RolePageResponse> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/roles page page={} size={} keyword={}", page, size, keyword);
        PageResult<RoleResult> resultPage = roleAdminService.page(new Pageable(page, size), keyword, currentUserId());
        List<RoleResponse> records = resultPage.getRecords().stream().map(RoleAdminController::toResponse).toList();
        return ResponseEntity
                .ok(new RolePageResponse(records, resultPage.getTotal(), resultPage.getPage(), resultPage.getSize()));
    }

    /**
     * 删除角色。
     *
     * @param id
     *        角色编码
     * @return 无内容响应
     */
    @Operation(summary = "删除角色")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/roles/{id} delete id={}", id);
        roleAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "启用角色")
    @PostMapping("/{id}/activate")
    public ResponseEntity<RoleResponse> activate(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/roles/{id}/activate id={}", id);
        return ResponseEntity.ok(toResponse(roleAdminService.activate(id, currentUserId())));
    }

    @Operation(summary = "停用角色")
    @PostMapping("/{id}/deactivate")
    public ResponseEntity<RoleResponse> deactivate(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/roles/{id}/deactivate id={}", id);
        return ResponseEntity.ok(toResponse(roleAdminService.deactivate(id, currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static RoleResponse toResponse(RoleResult result) {
        return new RoleResponse(result.getId(), result.getName(), result.getStatus(), result.getPermissionIds(),
                result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt(),
                result.isBuiltIn());
    }

}
