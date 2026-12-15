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

import com.drizzlepal.domains.auth.application.service.OrganizationAppService;
import com.drizzlepal.domains.auth.application.dto.CreateOrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationNodeAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateOrganizationAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.request.OrganizationCreateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.request.OrganizationUpdateInfraRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.response.OrganizationPageInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.OrganizationInfraResult;
import com.drizzlepal.domains.auth.infrastructure.controller.response.OrganizationTreeNodeInfraResult;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "组织管理")
@RestController
@RequestMapping("/api/admin/organizations")
public class OrganizationAdminInfraController implements InfrastructureController {

    /** 组织管理应用服务。 */
    private final OrganizationAppService organizationAdminService;

    /** 令牌上下文提供者（用于审计操作人）。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造OrganizationAdminInfraController。 */
    public OrganizationAdminInfraController(OrganizationAppService organizationAdminService,
            TokenContextProvider tokenContextProvider) {
        this.organizationAdminService = organizationAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建组织。
     *
     * @param request 创建请求
     * @return 创建后的组织
     */
    @Operation(summary = "创建组织")
    @TraceLog
    @PostMapping
    @RequirePermission("api.admin.organizations.create")
    public ResponseEntity<OrganizationInfraResult> create(@Valid @RequestBody OrganizationCreateInfraRequest request) {

        OrganizationAppDto result = organizationAdminService
                .create(new CreateOrganizationAppDto(request.getId(), request.getName(), request.getParentId(),
                        request.getSort(), request.getDescription(), request.getTagIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新组织。
     *
     * @param id      组织编码
     * @param request 更新请求
     * @return 更新后的组织
     */
    @Operation(summary = "更新组织")
    @TraceLog
    @PutMapping("/{id}")
    @RequirePermission("api.admin.organizations.update")
    public ResponseEntity<OrganizationInfraResult> update(@PathVariable String id,
            @Valid @RequestBody OrganizationUpdateInfraRequest request) {

        OrganizationAppDto result = organizationAdminService.update(new UpdateOrganizationAppDto(id, request.getName(),
                request.getParentId(), request.getSort(), request.getDescription(), request.getTagIds()),
                currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询组织详情。
     *
     * @param id 组织编码
     * @return 组织详情
     */
    @Operation(summary = "查询组织详情")
    @TraceLog
    @GetMapping("/{id}")
    @RequirePermission("api.admin.organizations.detail")
    public ResponseEntity<OrganizationInfraResult> findById(@PathVariable String id) {

        OrganizationAppDto result = organizationAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询组织树。
     *
     * @return 组织树节点列表
     */
    @Operation(summary = "查询组织树")
    @TraceLog
    @GetMapping("/tree")
    @RequirePermission("api.admin.organizations.tree")
    public ResponseEntity<List<OrganizationTreeNodeInfraResult>> findTree() {

        List<OrganizationNodeAppDto> tree = organizationAdminService.findTree(currentUserId());
        return ResponseEntity.ok(tree.stream().map(this::toTreeResponse).toList());
    }

    /**
     * 分页查询组织。
     *
     * @param page    当前页码
     * @param size    每页大小
     * @param keyword 名称关键字
     * @return 组织分页结果
     */
    @Operation(summary = "分页查询组织")
    @TraceLog
    @GetMapping
    @RequirePermission("api.admin.organizations.page")
    public ResponseEntity<OrganizationPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {

        PageResult<OrganizationAppDto> resultPage = organizationAdminService.page(new Pageable(page, size), keyword,
                currentUserId());
        List<OrganizationInfraResult> records = resultPage.getRecords().stream()
                .map(OrganizationAdminInfraController::toResponse).toList();
        return ResponseEntity.ok(new OrganizationPageInfraResult(records, resultPage.getTotal(), resultPage.getPage(),
                resultPage.getSize()));
    }

    /**
     * 删除组织。
     *
     * @param id 组织编码
     * @return 无内容响应
     */
    @Operation(summary = "删除组织")
    @TraceLog
    @DeleteMapping("/{id}")
    @RequirePermission("api.admin.organizations.delete")
    public ResponseEntity<Void> delete(@PathVariable String id) {

        organizationAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }
    /** 启用。 */

    @Operation(summary = "启用组织")
    @TraceLog
    @PostMapping("/{id}/activate")
    @RequirePermission("api.admin.organizations.update")
    public ResponseEntity<OrganizationInfraResult> activate(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(organizationAdminService.activate(id, currentUserId())));
    }
    /** 禁用。 */

    @Operation(summary = "停用组织")
    @TraceLog
    @PostMapping("/{id}/deactivate")
    @RequirePermission("api.admin.organizations.update")
    public ResponseEntity<OrganizationInfraResult> deactivate(@PathVariable String id) {

        return ResponseEntity.ok(toResponse(organizationAdminService.deactivate(id, currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static OrganizationInfraResult toResponse(OrganizationAppDto result) {
        return new OrganizationInfraResult(result.getId(), result.getName(), result.getParentId(), result.getSort(),
                result.getStatus().name(), result.getDescription(), result.getTagIds(), result.getCreatedBy(),
                result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt());
    }

    private OrganizationTreeNodeInfraResult toTreeResponse(OrganizationNodeAppDto node) {
        List<OrganizationTreeNodeInfraResult> children = node.getChildren().stream().map(this::toTreeResponse).toList();
        return new OrganizationTreeNodeInfraResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getStatus().name(), node.getDescription(), node.getTagIds(), node.getCreatedBy(),
                node.getUpdatedBy(), node.getCreatedAt(), node.getUpdatedAt(), children);
    }

}
