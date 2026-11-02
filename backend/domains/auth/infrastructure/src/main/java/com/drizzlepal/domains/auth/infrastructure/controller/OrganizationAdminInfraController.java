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
import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "组织管理")
@RestController
@RequestMapping("/api/admin/organizations")
public class OrganizationAdminInfraController implements InfrastructureController {

    private final OrganizationAppService organizationAdminService;

    private final TokenContextProvider tokenContextProvider;

    public OrganizationAdminInfraController(OrganizationAppService organizationAdminService,
            TokenContextProvider tokenContextProvider) {
        this.organizationAdminService = organizationAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建组织。
     *
     * @param request
     *        创建请求
     * @return 创建后的组织
     */
    @Operation(summary = "创建组织")
    @AuditLog(module = "auth-organization", action = "create", targetType = "organization")
    @PostMapping
    public ResponseEntity<OrganizationInfraResult> create(@Valid @RequestBody OrganizationCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/organizations create name={}", request.getName());
        OrganizationAppDto result = organizationAdminService
                .create(new CreateOrganizationAppDto(request.getId(), request.getName(), request.getParentId(),
                        request.getSort(), request.getDescription(), request.getTagIds()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新组织。
     *
     * @param id
     *        组织编码
     * @param request
     *        更新请求
     * @return 更新后的组织
     */
    @Operation(summary = "更新组织")
    @AuditLog(module = "auth-organization", action = "update", targetType = "organization")
    @PutMapping("/{id}")
    public ResponseEntity<OrganizationInfraResult> update(@PathVariable String id,
            @Valid @RequestBody OrganizationUpdateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/organizations/{id} update id={}", id);
        OrganizationAppDto result = organizationAdminService.update(new UpdateOrganizationAppDto(id, request.getName(),
                request.getParentId(), request.getSort(), request.getDescription(), request.getTagIds()),
                currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询组织详情。
     *
     * @param id
     *        组织编码
     * @return 组织详情
     */
    @Operation(summary = "查询组织详情")
    @AuditLog(module = "auth-organization", action = "detail", targetType = "organization")
    @GetMapping("/{id}")
    public ResponseEntity<OrganizationInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/organizations/{id} findById id={}", id);
        OrganizationAppDto result = organizationAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询组织树。
     *
     * @return 组织树节点列表
     */
    @Operation(summary = "查询组织树")
    @AuditLog(module = "auth-organization", action = "findTree", targetType = "organization")
    @GetMapping("/tree")
    public ResponseEntity<List<OrganizationTreeNodeInfraResult>> findTree() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/organizations/tree findTree");
        List<OrganizationNodeAppDto> tree = organizationAdminService.findTree(currentUserId());
        return ResponseEntity.ok(tree.stream().map(this::toTreeResponse).toList());
    }

    /**
     * 分页查询组织。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param keyword
     *        名称关键字
     * @return 组织分页结果
     */
    @Operation(summary = "分页查询组织")
    @AuditLog(module = "auth-organization", action = "page", targetType = "organization")
    @GetMapping
    public ResponseEntity<OrganizationPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/organizations page page={} size={} keyword={}", page, size, keyword);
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
     * @param id
     *        组织编码
     * @return 无内容响应
     */
    @Operation(summary = "删除组织")
    @AuditLog(module = "auth-organization", action = "delete", targetType = "organization")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/organizations/{id} delete id={}", id);
        organizationAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "启用组织")
    @AuditLog(module = "auth-organization", action = "activate", targetType = "organization")
    @PostMapping("/{id}/activate")
    public ResponseEntity<OrganizationInfraResult> activate(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/organizations/{id}/activate id={}", id);
        return ResponseEntity.ok(toResponse(organizationAdminService.activate(id, currentUserId())));
    }

    @Operation(summary = "停用组织")
    @AuditLog(module = "auth-organization", action = "deactivate", targetType = "organization")
    @PostMapping("/{id}/deactivate")
    public ResponseEntity<OrganizationInfraResult> deactivate(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/organizations/{id}/deactivate id={}", id);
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
