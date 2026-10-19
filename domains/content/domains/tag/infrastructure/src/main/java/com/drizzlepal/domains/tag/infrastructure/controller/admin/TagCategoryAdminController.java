package com.drizzlepal.domains.tag.infrastructure.controller.admin;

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

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryResult;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.infrastructure.controller.admin.dto.TagCategoryCreateRequest;
import com.drizzlepal.domains.tag.infrastructure.controller.admin.dto.TagCategoryPageResponse;
import com.drizzlepal.domains.tag.infrastructure.controller.admin.dto.TagCategoryResponse;
import com.drizzlepal.domains.tag.infrastructure.controller.admin.dto.TagCategoryTreeNodeResponse;
import com.drizzlepal.domains.tag.infrastructure.controller.admin.dto.TagCategoryUpdateRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "标签类别管理")
@RestController
@RequestMapping("/api/admin/tag-categories")
public class TagCategoryAdminController extends AbstractInfrastructureController {

    private final TagCategoryAdminService tagCategoryAdminService;

    private final TokenContextProvider tokenContextProvider;

    public TagCategoryAdminController(TagCategoryAdminService tagCategoryAdminService,
            TokenContextProvider tokenContextProvider) {
        this.tagCategoryAdminService = tagCategoryAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建标签类别。
     *
     * @param request
     *        创建标签类别请求
     * @return 创建后的标签类别响应
     */
    @Operation(summary = "创建标签类别")
    @AuditLog(module = "tag-category", action = "create", targetType = "tag-category")
    @PostMapping
    public ResponseEntity<TagCategoryResponse> create(@Valid @RequestBody TagCategoryCreateRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/tag-categories create name={}", request.getName());
        TagCategoryResult result = tagCategoryAdminService.create(new CreateTagCategoryCommand(request.getName(),
                request.getParentId(), request.getSort(), request.getDescription()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    /**
     * 更新标签类别。
     *
     * @param id
     *        标签类别ID
     * @param request
     *        更新标签类别请求
     * @return 更新后的标签类别响应
     */
    @Operation(summary = "更新标签类别")
    @AuditLog(module = "tag-category", action = "update", targetType = "tag-category")
    @PutMapping("/{id}")
    public ResponseEntity<TagCategoryResponse> update(@PathVariable String id,
            @Valid @RequestBody TagCategoryUpdateRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/tag-categories/{id} update id={}", id);
        TagCategoryResult result = tagCategoryAdminService.update(new UpdateTagCategoryCommand(id, request.getName(),
                request.getParentId(), request.getSort(), request.getDescription()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    @Operation(summary = "查询标签类别详情")
    @GetMapping("/{id}")
    public ResponseEntity<TagCategoryResponse> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tag-categories/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(tagCategoryAdminService.findById(id, currentUserId())));
    }

    /**
     * 查询标签类别树。
     *
     * @return 标签类别树节点响应列表
     */
    @Operation(summary = "查询标签类别树")
    @GetMapping("/tree")
    public ResponseEntity<List<TagCategoryTreeNodeResponse>> findTree() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tag-categories/tree findTree");
        return ResponseEntity
                .ok(tagCategoryAdminService.findTree(currentUserId()).stream().map(this::toTreeResponse).toList());
    }

    /**
     * 分页查询标签类别。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param keyword
     *        名称关键字
     * @return 标签类别分页响应
     */
    @Operation(summary = "分页查询标签类别")
    @GetMapping
    public ResponseEntity<TagCategoryPageResponse> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tag-categories page page={} size={} keyword={}", page, size,
                keyword);
        PageResult<TagCategoryResult> result = tagCategoryAdminService.page(new Pageable(page, size), keyword,
                currentUserId());
        return ResponseEntity
                .ok(new TagCategoryPageResponse(result.getRecords().stream().map(this::toResponse).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 删除标签类别。
     *
     * @param id
     *        标签类别ID
     * @return 无内容响应
     */
    @Operation(summary = "删除标签类别")
    @AuditLog(module = "tag-category", action = "delete", targetType = "tag-category")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/tag-categories/{id} delete id={}", id);
        tagCategoryAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private TagCategoryResponse toResponse(TagCategoryResult result) {
        return new TagCategoryResponse(result.getId(), result.getName(), result.getParentId(), result.getSort(),
                result.getDescription(), result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(),
                result.getUpdatedAt(), result.isBuiltIn());
    }

    private TagCategoryTreeNodeResponse toTreeResponse(TagCategoryTreeNode node) {
        return new TagCategoryTreeNodeResponse(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getCreatedBy(), node.getUpdatedBy(), node.getCreatedAt(),
                node.getUpdatedAt(), node.isBuiltIn(), node.getChildren().stream().map(this::toTreeResponse).toList());
    }

}
