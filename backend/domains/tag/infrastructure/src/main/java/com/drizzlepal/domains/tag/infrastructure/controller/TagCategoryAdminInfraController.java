package com.drizzlepal.domains.tag.infrastructure.controller;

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

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppService;
import com.drizzlepal.domains.tag.infrastructure.controller.request.TagCategoryCreateInfraRequest;
import com.drizzlepal.domains.tag.infrastructure.controller.request.TagCategoryUpdateInfraRequest;
import com.drizzlepal.domains.tag.infrastructure.controller.response.TagCategoryPageInfraResult;
import com.drizzlepal.domains.tag.infrastructure.controller.response.TagCategoryInfraResult;
import com.drizzlepal.domains.tag.infrastructure.controller.response.TagCategoryTreeNodeInfraResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "标签类别管理")
@RestController
@RequestMapping("/api/admin/tag-categories")
public class TagCategoryAdminInfraController implements InfrastructureController {

    private final TagCategoryAppService tagCategoryAdminService;

    private final TokenContextProvider tokenContextProvider;

    public TagCategoryAdminInfraController(TagCategoryAppService tagCategoryAdminService,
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
    public ResponseEntity<TagCategoryInfraResult> create(@Valid @RequestBody TagCategoryCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/tag-categories create name={}", request.getName());
        TagCategoryAppDto result = tagCategoryAdminService.create(new CreateTagCategoryAppDto(request.getName(),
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
    public ResponseEntity<TagCategoryInfraResult> update(@PathVariable String id,
            @Valid @RequestBody TagCategoryUpdateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/tag-categories/{id} update id={}", id);
        TagCategoryAppDto result = tagCategoryAdminService.update(new UpdateTagCategoryAppDto(id, request.getName(),
                request.getParentId(), request.getSort(), request.getDescription()), currentUserId());
        return ResponseEntity.ok(toResponse(result));
    }

    @Operation(summary = "查询标签类别详情")
    @AuditLog(module = "tag-category", action = "findById", targetType = "tag-category")
    @GetMapping("/{id}")
    public ResponseEntity<TagCategoryInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tag-categories/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(tagCategoryAdminService.findById(id, currentUserId())));
    }

    /**
     * 查询标签类别树。
     *
     * @return 标签类别树节点响应列表
     */
    @Operation(summary = "查询标签类别树")
    @AuditLog(module = "tag-category", action = "findTree", targetType = "tag-category")
    @GetMapping("/tree")
    public ResponseEntity<List<TagCategoryTreeNodeInfraResult>> findTree() {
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
    @AuditLog(module = "tag-category", action = "page", targetType = "tag-category")
    @GetMapping
    public ResponseEntity<TagCategoryPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tag-categories page page={} size={} keyword={}", page, size,
                keyword);
        PageResult<TagCategoryAppDto> result = tagCategoryAdminService.page(new Pageable(page, size), keyword,
                currentUserId());
        return ResponseEntity
                .ok(new TagCategoryPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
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

    private TagCategoryInfraResult toResponse(TagCategoryAppDto result) {
        return new TagCategoryInfraResult(result.getId(), result.getName(), result.getParentId(), result.getSort(),
                result.getDescription(), result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(),
                result.getUpdatedAt(), result.isBuiltIn());
    }

    private TagCategoryTreeNodeInfraResult toTreeResponse(TagCategoryNodeAppDto node) {
        return new TagCategoryTreeNodeInfraResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getCreatedBy(), node.getUpdatedBy(), node.getCreatedAt(),
                node.getUpdatedAt(), node.isBuiltIn(), node.getChildren().stream().map(this::toTreeResponse).toList());
    }

}
