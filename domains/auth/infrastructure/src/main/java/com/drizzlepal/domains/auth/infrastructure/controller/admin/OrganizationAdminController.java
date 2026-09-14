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

import com.drizzlepal.domains.auth.application.admin.OrganizationAdminService;
import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationResult;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationTreeNode;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.OrganizationCreateRequest;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.OrganizationPageResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.OrganizationResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.OrganizationTreeNodeResponse;
import com.drizzlepal.domains.auth.infrastructure.controller.admin.dto.OrganizationUpdateRequest;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "组织管理")
@RestController
@RequestMapping("/api/admin/organizations")
public class OrganizationAdminController extends AbstractInfrastructureController {

    private final OrganizationAdminService organizationAdminService;

    private final TokenContextProvider tokenContextProvider;

    public OrganizationAdminController(OrganizationAdminService organizationAdminService,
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
    @PostMapping
    public ResponseEntity<OrganizationResponse> create(@Valid @RequestBody OrganizationCreateRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/organizations create name={}", request.getName());
        OrganizationResult result = organizationAdminService
                .create(new CreateOrganizationCommand(request.getId(), request.getName(), request.getParentId(),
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
    @PutMapping("/{id}")
    public ResponseEntity<OrganizationResponse> update(@PathVariable String id,
            @Valid @RequestBody OrganizationUpdateRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/organizations/{id} update id={}", id);
        OrganizationResult result = organizationAdminService.update(new UpdateOrganizationCommand(id, request.getName(),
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
    @GetMapping("/{id}")
    public ResponseEntity<OrganizationResponse> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/organizations/{id} findById id={}", id);
        OrganizationResult result = organizationAdminService.findById(id, currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 查询组织树。
     *
     * @return 组织树节点列表
     */
    @Operation(summary = "查询组织树")
    @GetMapping("/tree")
    public ResponseEntity<List<OrganizationTreeNodeResponse>> findTree() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/organizations/tree findTree");
        List<OrganizationTreeNode> tree = organizationAdminService.findTree(currentUserId());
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
    @GetMapping
    public ResponseEntity<OrganizationPageResponse> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/organizations page page={} size={} keyword={}", page, size, keyword);
        PageResult<OrganizationResult> resultPage = organizationAdminService.page(new Pageable(page, size), keyword,
                currentUserId());
        List<OrganizationResponse> records = resultPage.getRecords().stream()
                .map(OrganizationAdminController::toResponse).toList();
        return ResponseEntity.ok(new OrganizationPageResponse(records, resultPage.getTotal(), resultPage.getPage(),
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
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/organizations/{id} delete id={}", id);
        organizationAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "启用组织")
    @PostMapping("/{id}/activate")
    public ResponseEntity<OrganizationResponse> activate(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/organizations/{id}/activate id={}", id);
        return ResponseEntity.ok(toResponse(organizationAdminService.activate(id, currentUserId())));
    }

    @Operation(summary = "停用组织")
    @PostMapping("/{id}/deactivate")
    public ResponseEntity<OrganizationResponse> deactivate(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/organizations/{id}/deactivate id={}", id);
        return ResponseEntity.ok(toResponse(organizationAdminService.deactivate(id, currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private static OrganizationResponse toResponse(OrganizationResult result) {
        return new OrganizationResponse(result.getId(), result.getName(), result.getParentId(), result.getSort(),
                result.getStatus().name(), result.getDescription(), result.getTagIds(), result.getCreatedBy(),
                result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt());
    }

    private OrganizationTreeNodeResponse toTreeResponse(OrganizationTreeNode node) {
        List<OrganizationTreeNodeResponse> children = node.getChildren().stream().map(this::toTreeResponse).toList();
        return new OrganizationTreeNodeResponse(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getStatus().name(), node.getDescription(), node.getTagIds(), node.getCreatedBy(),
                node.getUpdatedBy(), node.getCreatedAt(), node.getUpdatedAt(), children);
    }

}
