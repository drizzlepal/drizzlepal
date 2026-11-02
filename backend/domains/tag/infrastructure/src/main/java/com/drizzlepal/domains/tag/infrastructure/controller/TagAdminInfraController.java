package com.drizzlepal.domains.tag.infrastructure.controller;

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
import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.tag.application.service.TagAppService;
import com.drizzlepal.domains.tag.infrastructure.controller.request.TagCreateInfraRequest;
import com.drizzlepal.domains.tag.infrastructure.controller.request.TagMergeInfraRequest;
import com.drizzlepal.domains.tag.infrastructure.controller.request.TagUpdateInfraRequest;
import com.drizzlepal.domains.tag.infrastructure.controller.response.TagPageInfraResult;
import com.drizzlepal.domains.tag.infrastructure.controller.response.TagInfraResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "标签管理")
@RestController
@RequestMapping("/api/admin/tags")
public class TagAdminInfraController implements InfrastructureController {

    private final TagAppService tagAdminService;

    private final TokenContextProvider tokenContextProvider;

    public TagAdminInfraController(TagAppService tagAdminService, TokenContextProvider tokenContextProvider) {
        this.tagAdminService = tagAdminService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建标签。
     *
     * @param request
     *        创建标签请求
     * @return 创建后的标签响应
     */
    @Operation(summary = "创建标签")
    @AuditLog(module = "tag", action = "create", targetType = "tag")
    @PostMapping
    public ResponseEntity<TagInfraResult> create(@Valid @RequestBody TagCreateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/tags create name={} slug={} categoryIds={}", request.getName(),
                request.getSlug(), request.getCategoryIds());
        return ResponseEntity
                .ok(toResponse(
                        tagAdminService.create(
                                new CreateTagAppDto(request.getName(), request.getSlug(), request.getCategoryIds(),
                                        request.getColor(), request.getDescription(), request.getAliases()),
                                currentUserId())));
    }

    /**
     * 更新标签。
     *
     * @param id
     *        标签ID
     * @param request
     *        更新标签请求
     * @return 更新后的标签响应
     */
    @Operation(summary = "更新标签")
    @AuditLog(module = "tag", action = "update", targetType = "tag")
    @PutMapping("/{id}")
    public ResponseEntity<TagInfraResult> update(@PathVariable String id,
            @Valid @RequestBody TagUpdateInfraRequest request) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/tags/{id} update id={}", id);
        return ResponseEntity
                .ok(toResponse(
                        tagAdminService.update(
                                new UpdateTagAppDto(id, request.getName(), request.getSlug(), request.getCategoryIds(),
                                        request.getColor(), request.getDescription(), request.getAliases()),
                                currentUserId())));
    }

    @Operation(summary = "查询标签详情")
    @AuditLog(module = "tag", action = "findById", targetType = "tag")
    @GetMapping("/{id}")
    public ResponseEntity<TagInfraResult> findById(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tags/{id} findById id={}", id);
        return ResponseEntity.ok(toResponse(tagAdminService.findById(id, currentUserId())));
    }

    /**
     * 分页查询标签。
     *
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     * @param keyword
     *        名称关键字
     * @param categoryId
     *        所属类别ID
     * @return 标签分页响应
     */
    @Operation(summary = "分页查询标签")
    @AuditLog(module = "tag", action = "page", targetType = "tag")
    @GetMapping
    public ResponseEntity<TagPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String categoryId) {
        LogUtils.interfaceLog("接口调用 GET /api/admin/tags page page={} size={} keyword={} categoryId={}", page, size,
                keyword, categoryId);
        PageResult<TagAppDto> result = tagAdminService.page(new Pageable(page, size), keyword, categoryId,
                currentUserId());
        return ResponseEntity.ok(new TagPageInfraResult(result.getRecords().stream().map(this::toResponse).toList(),
                result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 删除标签。
     *
     * @param id
     *        标签ID
     * @return 无内容响应
     */
    @Operation(summary = "删除标签")
    @AuditLog(module = "tag", action = "delete", targetType = "tag")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        LogUtils.interfaceLog("接口调用 DELETE /api/admin/tags/{id} delete id={}", id);
        tagAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 合并标签。
     *
     * @param request
     *        合并请求
     * @return 合并后的标签响应
     */
    @Operation(summary = "合并标签")
    @AuditLog(module = "tag", action = "merge", targetType = "tag")
    @PostMapping("/merge")
    public ResponseEntity<TagInfraResult> merge(@Valid @RequestBody TagMergeInfraRequest request) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/tags/merge sourceId={} targetId={}", request.getSourceId(),
                request.getTargetId());
        return ResponseEntity.ok(toResponse(tagAdminService
                .merge(new MergeTagAppDto(request.getSourceId(), request.getTargetId()), currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

    private TagInfraResult toResponse(TagAppDto result) {
        return new TagInfraResult(result.getId(), result.getName(), result.getSlug(), result.getCategoryIds(),
                result.getColor(), result.getDescription(), result.getAliases(), result.getUsageCount(),
                result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt(),
                result.isBuiltIn());
    }

}
