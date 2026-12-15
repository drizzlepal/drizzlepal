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

import com.drizzlepal.domains.auth.application.service.UserAppService;
import com.drizzlepal.domains.auth.application.dto.CreateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.request.UserCreateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.UserUpdateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.UserPageInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.UserInfraResult;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/api/admin/users")
public class UserAdminInfraController implements InfrastructureController {

    /** 用户管理应用服务。 */
    private final UserAppService userAdminService;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造UserAdminInfraController。 */
    public UserAdminInfraController(UserAppService userAdminService, TokenContextProvider tokenContextProvider) {
        this.userAdminService = userAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建用户。
     *
     * @param request 创建请求
     * @return 创建后的用户
     */
    @Operation(summary = "创建用户")
    @TraceLog
    @PostMapping
    @RequirePermission("api.admin.users.create")
    public ResponseEntity<UserInfraResult> create(@Valid @RequestBody UserCreateInfraRequest request) {

        UserAppDto result = userAdminService.create(new CreateUserAppDto(request.getId(), request.getUsername(),
                request.getPassword(), request.getEmail(), request.getMobile(), request.getRoleIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新用户。
     *
     * @param id      用户编码
     * @param request 更新请求
     * @return 更新后的用户
     */
    @Operation(summary = "更新用户")
    @TraceLog
    @PutMapping("/{id}")
    @RequirePermission("api.admin.users.update")
    public ResponseEntity<UserInfraResult> update(@PathVariable String id,
            @Valid @RequestBody UserUpdateInfraRequest request) {

        String operatorId = currentUserId();
        UserAppDto result = userAdminService.update(
                new UpdateUserAppDto(id, request.getEmail(), request.getMobile(), request.getRoleIds()), operatorId);
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询用户详情。
     *
     * @param id 用户编码
     * @return 用户详情
     */
    @Operation(summary = "查询用户详情")
    @TraceLog
    @GetMapping("/{id}")
    @RequirePermission("api.admin.users.detail")
    public ResponseEntity<UserInfraResult> findById(@PathVariable String id) {

        UserAppDto result = userAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 分页查询用户。
     *
     * @param page    当前页码
     * @param size    每页大小
     * @param keyword 名称关键字
     * @return 用户分页结果
     */
    @Operation(summary = "分页查询用户")
    @TraceLog
    @GetMapping
    @RequirePermission("api.admin.users.page")
    public ResponseEntity<UserPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {

        PageResult<UserAppDto> resultPage = userAdminService.page(new Pageable(page, size), keyword, currentUserId());
        List<UserInfraResult> records = resultPage.getRecords().stream().map(UserAdminInfraController::toResponse)
                .toList();
        return ResponseEntity.ok(
                new UserPageInfraResult(records, resultPage.getTotal(), resultPage.getPage(), resultPage.getSize()));
    }

    /**
     * 删除用户。
     *
     * @param id 用户编码
     * @return 无内容响应
     */
    @Operation(summary = "删除用户")
    @TraceLog
    @DeleteMapping("/{id}")
    @RequirePermission("api.admin.users.delete")
    public ResponseEntity<Void> delete(@PathVariable String id) {

        userAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }
    /** 启用。 */

    @Operation(summary = "启用用户")
    @TraceLog
    @PostMapping("/{id}/activate")
    @RequirePermission("api.admin.users.update")
    public ResponseEntity<UserInfraResult> activate(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(userAdminService.activate(id, currentUserId())));
    }
    /** 禁用。 */

    @Operation(summary = "停用用户")
    @TraceLog
    @PostMapping("/{id}/deactivate")
    @RequirePermission("api.admin.users.update")
    public ResponseEntity<UserInfraResult> deactivate(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(userAdminService.deactivate(id, currentUserId())));
    }
    /** 锁定。 */

    @Operation(summary = "锁定用户")
    @TraceLog
    @PostMapping("/{id}/lock")
    @RequirePermission("api.admin.users.update")
    public ResponseEntity<UserInfraResult> lock(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(userAdminService.lock(id, currentUserId())));
    }
    /** 解锁。 */

    @Operation(summary = "解锁用户")
    @TraceLog
    @PostMapping("/{id}/unlock")
    @RequirePermission("api.admin.users.update")
    public ResponseEntity<UserInfraResult> unlock(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(userAdminService.unlock(id, currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static UserInfraResult toResponse(UserAppDto result) {
        return new UserInfraResult(result.getId(), result.getUsername(), result.getEmail(), result.getMobile(),
                result.getStatus(), result.getRoleIds(), result.getCreatedBy(), result.getUpdatedBy(),
                result.getCreatedAt(), result.getUpdatedAt(), result.isBuiltIn());
    }

}
