package com.drizzlepal.domains.content.infrastructure.controller;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.dto.AttachmentViewStreamAppDto;
import com.drizzlepal.domains.content.application.dto.ContentAppDto;
import com.drizzlepal.domains.content.application.dto.CreateContentAppDto;
import com.drizzlepal.domains.content.application.dto.RevisionAppDto;
import com.drizzlepal.domains.content.application.dto.ShareAppDto;
import com.drizzlepal.domains.content.application.dto.UpdateContentAppDto;
import com.drizzlepal.domains.content.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.content.application.port.ContentAuthorizationAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.domain.model.valueobject.AuthConstantsDomainValueObj;
import com.drizzlepal.domains.content.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.controller.request.ContentCreateInfraRequest;
import com.drizzlepal.domains.content.infrastructure.controller.request.ContentUpdateInfraRequest;
import com.drizzlepal.domains.content.infrastructure.controller.response.AttachmentInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentHighlightInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentPageInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentTagInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ContentTagTreeInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.RevisionInfraResult;
import com.drizzlepal.domains.content.infrastructure.controller.response.ShareInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 个人内容 HTTP 控制器。 */
@Tag(name = "个人内容")
@RestController
@RequestMapping("/api/contents")
public class ContentInfraController implements InfrastructureController {

    /** 内容应用服务。 */
    private final ContentAppService contentService;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造 ContentInfraController。
     *
     * @param contentService       内容应用服务
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ContentInfraController(ContentAppService contentService, TokenContextProvider tokenContextProvider) {
        this.contentService = contentService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 创建个人内容。
     *
     * @param request 创建请求
     * @return 创建后的内容
     */
    @Operation(summary = "创建个人内容")
    @TraceLog
    @PostMapping
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_CREATE)
    public ResponseEntity<ContentInfraResult> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ContentCreateInfraRequest request) {

        return ResponseEntity.ok(toContentResponse(
                contentService.create(toCreateCommand(request, idempotencyKey), currentUserId()), true));
    }

    /**
     * 更新个人内容。
     *
     * @param id      内容 ID
     * @param request 更新请求
     * @return 更新后的内容
     */
    @Operation(summary = "更新个人内容")
    @TraceLog
    @PutMapping("/{id}")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_UPDATE)
    public ResponseEntity<ContentInfraResult> update(@PathVariable String id,
            @Valid @RequestBody ContentUpdateInfraRequest request) {

        return ResponseEntity
                .ok(toContentResponse(contentService.update(toUpdateCommand(id, request), currentUserId()), true));
    }

    /**
     * 查询个人内容详情。
     *
     * @param id 内容 ID
     * @return 内容详情
     */
    @Operation(summary = "查询个人内容详情")
    @TraceLog
    @GetMapping("/{id}")
    public ResponseEntity<ContentInfraResult> findById(@PathVariable String id) {

        return ResponseEntity.ok(toContentResponse(contentService.findById(id, currentReaderId()), true));
    }

    /**
     * 分页或模糊查询个人内容。
     *
     * @param page     页码
     * @param size     每页大小
     * @param keyword  关键字
     * @param type     内容类型
     * @param tagIds   标签 ID 列表
     * @param search   是否使用全文检索
     * @param scope    数据范围（public 表示全站公开口径 PUBLISHED+PUBLIC，缺省为个人内容）
     * @param withBody 是否返回正文；首页/列表类只需要标签与摘要，关掉可省掉成兆的 JSON
     * @param sort     公开内容排序策略（HEAT/LATEST/FEYNMAN，缺省热度；FEYNMAN 未登录回退热度）
     * @return 内容分页结果
     */
    @Operation(summary = "分页/模糊查询个人内容")
    @TraceLog
    @GetMapping
    public ResponseEntity<ContentPageInfraResult> page(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type, @RequestParam(required = false) List<String> tagIds,
            @RequestParam(defaultValue = "false") boolean search, @RequestParam(required = false) String scope,
            @RequestParam(defaultValue = "true") boolean withBody, @RequestParam(required = false) String sort) {
        boolean publicScope = "public".equalsIgnoreCase(scope);
        PageResult<ContentAppDto> result;
        if (publicScope) {
            result = search ? contentService.publicSearch(page, size, keyword, type, tagIds)
                    : contentService.publicPage(page, size, keyword, type, tagIds, sort, currentReaderId());
        } else {
            result = search ? contentService.search(page, size, keyword, type, tagIds, currentReaderId())
                    : contentService.page(page, size, keyword, type, tagIds, currentReaderId());
        }
        return ResponseEntity
                .ok(new ContentPageInfraResult(
                        result.getRecords().stream().map(record -> toContentResponse(record, withBody)).toList(),
                        result.getTotal(), result.getPage(), result.getSize()));
    }

    /**
     * 删除个人内容。
     *
     * @param id 内容 ID
     * @return 空响应
     */
    @Operation(summary = "删除个人内容")
    @TraceLog
    @DeleteMapping("/{id}")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_DELETE)
    public ResponseEntity<Void> delete(@PathVariable String id) {

        contentService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 发布内容。
     *
     * @param id 内容 ID
     * @return 发布后的内容
     */
    @Operation(summary = "发布内容")
    @TraceLog
    @PostMapping("/{id}/publish")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_PUBLISH)
    public ResponseEntity<ContentInfraResult> publish(@PathVariable String id) {

        return ResponseEntity.ok(toContentResponse(contentService.publish(id, currentUserId()), true));
    }

    /**
     * 取消发布内容。
     *
     * @param id 内容 ID
     * @return 取消发布后的内容
     */
    @Operation(summary = "取消发布内容")
    @TraceLog
    @PostMapping("/{id}/unpublish")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_PUBLISH)
    public ResponseEntity<ContentInfraResult> unpublish(@PathVariable String id) {

        return ResponseEntity.ok(toContentResponse(contentService.unpublish(id, currentUserId()), true));
    }

    /**
     * 归档内容。
     *
     * @param id 内容 ID
     * @return 归档后的内容
     */
    @Operation(summary = "归档内容")
    @TraceLog
    @PostMapping("/{id}/archive")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ARCHIVE)
    public ResponseEntity<ContentInfraResult> archive(@PathVariable String id) {

        return ResponseEntity.ok(toContentResponse(contentService.archive(id, currentUserId()), true));
    }

    /**
     * 取消归档内容。
     *
     * @param id 内容 ID
     * @return 取消归档后的内容
     */
    @Operation(summary = "取消归档内容")
    @TraceLog
    @PostMapping("/{id}/unarchive")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ARCHIVE)
    public ResponseEntity<ContentInfraResult> unarchive(@PathVariable String id) {

        return ResponseEntity.ok(toContentResponse(contentService.unarchive(id, currentUserId()), true));
    }

    /**
     * 查询内容附件列表。
     *
     * @param id 内容 ID
     * @return 附件列表
     */
    @Operation(summary = "查询内容附件列表")
    @TraceLog
    @GetMapping("/{id}/attachments")
    public ResponseEntity<List<AttachmentInfraResult>> listAttachments(@PathVariable String id) {
        return ResponseEntity.ok(
                contentService.listAttachments(id, currentUserId()).stream().map(this::toAttachmentResponse).toList());
    }

    /**
     * 上传内容附件。
     *
     * @param id   内容 ID
     * @param file 上传文件
     * @return 附件信息
     */
    @Operation(summary = "上传内容附件")
    @TraceLog
    @PostMapping("/{id}/attachments")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    public ResponseEntity<AttachmentInfraResult> addAttachment(@PathVariable String id,
            @RequestPart("file") MultipartFile file) {
        AttachmentAppDto result;
        try {
            result = contentService.addAttachment(id, currentUserId(), file.getOriginalFilename(),
                    file.getContentType(), file.getSize(), file.getInputStream());
        } catch (java.io.IOException e) {
            throw new RuntimeException("读取上传文件失败", e);
        }
        return ResponseEntity.ok(toAttachmentResponse(result));
    }

    /**
     * 获取附件访问直链（后端代理路径）。
     *
     * <p>
     * 返回的 URL 为后端代理路径（/api/contents/{id}/attachments/{attachmentId}/raw），前端浏览器
     * 访问时由后端从对象存储代理返回字节流，不再直连 MinIO。
     * </p>
     *
     * @param id           内容 ID
     * @param attachmentId 附件 ID
     * @return 附件信息（含后端代理访问链接）
     */
    @Operation(summary = "获取附件访问直链")
    @TraceLog
    @GetMapping("/{id}/attachments/{attachmentId}/url")
    public ResponseEntity<AttachmentInfraResult> getAttachmentUrl(@PathVariable String id,
            @PathVariable String attachmentId) {
        String url = contentService.getAttachmentUrl(id, attachmentId, currentUserId());
        return ResponseEntity.ok(new AttachmentInfraResult(attachmentId, id, null, null, 0, null, url));
    }

    /**
     * 读取附件文件（站内图片等静态资源口径，后端代理对象存储）。
     *
     * <p>
     * 内容为 PUBLISHED + PUBLIC 时匿名可访问，其余情况要求属主；命中后直接返回对象存储对象字节流， 前端浏览器经 Next.js
     * 重写到本端点即可，不再直连 MinIO。
     * </p>
     *
     * @param id           内容 ID
     * @param attachmentId 附件 ID
     * @return 附件字节流，响应头携带 Content-Type 与 Content-Disposition
     */
    @Operation(summary = "读取附件文件")
    @TraceLog
    @GetMapping(value = "/{id}/attachments/{attachmentId}/raw", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> readAttachment(@PathVariable String id, @PathVariable String attachmentId) {
        AttachmentViewStreamAppDto stream = contentService.getAttachmentViewStreamAppDto(id, attachmentId,
                currentReaderId());
        try (InputStream inputStream = stream.getInputStream()) {
            byte[] data = inputStream.readAllBytes();
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(stream.getMimeType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + stream.getFileName() + "\"")
                    .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(stream.getSizeBytes())).body(data);
        } catch (IOException e) {
            throw new RuntimeException("读取附件失败 attachmentId=" + attachmentId, e);
        }
    }

    /**
     * 删除内容附件。
     *
     * @param id           内容 ID
     * @param attachmentId 附件 ID
     * @return 空响应
     */
    @Operation(summary = "删除内容附件")
    @TraceLog
    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    public ResponseEntity<Void> deleteAttachment(@PathVariable String id, @PathVariable String attachmentId) {
        contentService.deleteAttachment(id, attachmentId, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 归档内容附件（正文解除引用时调用），不物理删除 MinIO 对象，30 天内可恢复。
     *
     * @param id           内容 ID
     * @param attachmentId 附件 ID
     * @return 空响应
     */
    @Operation(summary = "归档内容附件")
    @TraceLog
    @PostMapping("/{id}/attachments/{attachmentId}/archive")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    public ResponseEntity<Void> archiveAttachment(@PathVariable String id, @PathVariable String attachmentId) {
        contentService.archiveAttachment(id, attachmentId, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 恢复已归档附件，取消归档标记。
     *
     * @param id           内容 ID
     * @param attachmentId 附件 ID
     * @return 空响应
     */
    @Operation(summary = "恢复内容附件")
    @TraceLog
    @PostMapping("/{id}/attachments/{attachmentId}/restore")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    public ResponseEntity<Void> restoreAttachment(@PathVariable String id, @PathVariable String attachmentId) {
        contentService.restoreAttachment(id, attachmentId, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 立即彻底删除附件（物理删除 MinIO 对象并移除数据库记录）。
     *
     * @param id           内容 ID
     * @param attachmentId 附件 ID
     * @return 空响应
     */
    @Operation(summary = "彻底删除内容附件")
    @TraceLog
    @DeleteMapping("/{id}/attachments/{attachmentId}/purge")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    public ResponseEntity<Void> purgeAttachment(@PathVariable String id, @PathVariable String attachmentId) {
        contentService.purgeAttachment(id, attachmentId, currentUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * 查询内容修订历史。
     *
     * @param id 内容 ID
     * @return 修订版本列表
     */
    @Operation(summary = "查询内容修订历史")
    @TraceLog
    @GetMapping("/{id}/revisions")
    public ResponseEntity<List<RevisionInfraResult>> listRevisions(@PathVariable String id) {

        return ResponseEntity
                .ok(contentService.listRevisions(id, currentUserId()).stream().map(this::toRevisionResponse).toList());
    }

    /**
     * 查询内容指定修订版本。
     *
     * @param id    内容 ID
     * @param revNo 修订版本号
     * @return 指定修订版本
     */
    @Operation(summary = "查询内容指定修订版本")
    @TraceLog
    @GetMapping("/{id}/revisions/{revNo}")
    public ResponseEntity<RevisionInfraResult> getRevision(@PathVariable String id, @PathVariable int revNo) {

        return ResponseEntity.ok(toRevisionResponse(contentService.getRevision(id, revNo, currentUserId())));
    }

    /**
     * 回滚内容到指定版本。
     *
     * @param id    内容 ID
     * @param revNo 修订版本号
     * @return 回滚后的内容
     */
    @Operation(summary = "回滚内容到指定版本")
    @TraceLog
    @PostMapping("/{id}/revisions/{revNo}/revert")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_UPDATE)
    public ResponseEntity<ContentInfraResult> revert(@PathVariable String id, @PathVariable int revNo) {
        return ResponseEntity.ok(toContentResponse(contentService.revert(id, revNo, currentUserId()), true));
    }

    /**
     * 获取内容标签类别树（含标签）。
     *
     * @return 标签类别树
     */
    @Operation(summary = "获取内容标签类别树（含标签）")
    @TraceLog
    @GetMapping("/tags/tree")
    public ResponseEntity<List<ContentTagTreeInfraResult>> getTagTree() {
        return ResponseEntity.ok(contentService.getTagTree().stream().map(this::toTagTreeResponse).toList());
    }

    /**
     * 全量重建内容全文索引（管理端运维操作，本品仅 SUPER ADMIN 可调用）。
     *
     * @return 成功索引的内容数量
     */
    @Operation(summary = "全量重建内容全文索引")
    @TraceLog
    @PostMapping("/reindex")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_INDEX_REBUILD)
    public ResponseEntity<Map<String, Integer>> reindex() {
        int indexed = contentService.reindexAll(currentUserId());
        return ResponseEntity.ok(Map.of("indexed", indexed));
    }

    /**
     * 创建内容公开分享链接。
     *
     * @param id 内容 ID
     * @return 分享链接
     */
    @Operation(summary = "创建内容公开分享链接")
    @TraceLog
    @PostMapping("/{id}/shares")
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_UPDATE)
    public ResponseEntity<ShareInfraResult> createShare(@PathVariable String id) {
        return ResponseEntity.ok(toShareResponse(contentService.createShare(id, currentUserId())));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }

    /**
     * 读取当前用户 ID：未登录时降级为匿名用户（公开只读语义，由 ContentAppServiceImpl 匿名分支处理）。
     *
     * @return 当前用户 ID 或匿名用户 ID
     */
    private String currentReaderId() {
        return tokenContextProvider.getUserId().orElseGet(() -> AuthConstantsDomainValueObj.ANONYMOUS_USER_ID);
    }

    private CreateContentAppDto toCreateCommand(ContentCreateInfraRequest request, String idempotencyKey) {
        return new CreateContentAppDto(request.getType(), request.getTitle(), request.getSummary(),
                request.getBodyFormat(), request.getBody(), request.getVisibility(), request.getCoverObjectKey(),
                request.getTagIds(), idempotencyKey);
    }

    private UpdateContentAppDto toUpdateCommand(String id, ContentUpdateInfraRequest request) {
        return new UpdateContentAppDto(id, request.getType(), request.getTitle(), request.getSummary(),
                request.getBodyFormat(), request.getBody(), request.getVisibility(), request.getCoverObjectKey(),
                request.getTagIds(), request.getChangeNote());
    }

    /**
     * 内容领域对象 → 出参。
     *
     * @param result   内容对象
     * @param withBody 是否携带正文；列表/聚合场景传 false，正文与高亮正文一并置空
     * @return 出参
     */
    private ContentInfraResult toContentResponse(ContentAppDto result, boolean withBody) {
        List<ContentTagInfraResult> tags = result.getTags().stream().map(tag -> new ContentTagInfraResult(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        List<AttachmentInfraResult> attachments = result.getAttachments().stream().map(this::toAttachmentResponse)
                .toList();
        ContentHighlightInfraResult highlight = result.getHighlight() == null ? null
                : new ContentHighlightInfraResult(result.getHighlight().getTitle(), result.getHighlight().getSummary(),
                        withBody ? result.getHighlight().getBody() : null,
                        result.getHighlight().getAttachmentText());
        return new ContentInfraResult(result.getId(), result.getOwnerId(), result.getAuthorName(), result.getType(),
                result.getTitle(), result.getSummary(), result.getBodyFormat(), withBody ? result.getBody() : null,
                result.getStatus(),
                result.getVisibility(), result.getCoverObjectKey(), result.getHeatScore(), tags, attachments, highlight,
                result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt());
    }

    private ContentTagTreeInfraResult toTagTreeResponse(TagCategoryNodeDomainValueObj node) {
        List<ContentTagInfraResult> tags = node.getTags().stream().map(tag -> new ContentTagInfraResult(tag.getId(),
                tag.getName(), tag.getCategoryIds(), tag.getColor(), tag.getDescription())).toList();
        return new ContentTagTreeInfraResult(node.getId(), node.getName(), node.getParentId(), node.getSort(),
                node.getDescription(), node.getChildren().stream().map(this::toTagTreeResponse).toList(), tags);
    }

    private AttachmentInfraResult toAttachmentResponse(AttachmentAppDto result) {
        return new AttachmentInfraResult(result.getId(), result.getContentId(), result.getFileName(),
                result.getMimeType(), result.getSizeBytes(), result.getKind(), result.getUrl(), result.getArchived(),
                result.getArchivedAt(), result.getPurgeAt());
    }

    /**
     * 管理端：分页列出所有附件（含归档态），支持关键字、类型与归档筛选、排序。
     *
     * @return 附件分页结果
     */
    @Operation(summary = "管理端：分页列出所有附件")
    @TraceLog
    @GetMapping("/admin/contents/attachments")
    public ResponseEntity<PageResult<AttachmentInfraResult>> listAllAttachments(
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword, @RequestParam(required = false) String kind,
            @RequestParam(required = false) Boolean archived, @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "false") boolean asc) {
        String ownerId = currentUserId();
        PageResult<AttachmentAppDto> resultPage = contentService.listAttachments(page, size, keyword, kind, archived,
                sortBy, asc, ownerId);
        PageResult<AttachmentInfraResult> responsePage = new PageResult<>(
                resultPage.getRecords().stream()
                        .map(r -> new AttachmentInfraResult(r.getId(), r.getContentId(), r.getFileName(),
                                r.getMimeType(), r.getSizeBytes(), r.getKind(), r.getUrl(), r.getArchived(),
                                r.getArchivedAt(), r.getPurgeAt(), r.getCreatedAt(), r.getContentTitle()))
                        .toList(),
                resultPage.getTotal(), resultPage.getPage(), resultPage.getSize());
        return ResponseEntity.ok(responsePage);
    }

    /**
     * 管理端：物理删除已超彻底删除时限的归档附件（后台定时任务调用）。
     *
     * @return 本次清理的附件数量
     */
    @Operation(summary = "管理端：清理到期归档附件")
    @TraceLog
    @PostMapping("/admin/contents/attachments/purge")
    public ResponseEntity<Map<String, Integer>> purgeArchivedAttachments() {

        int count = contentService.purgeArchivedAttachments();
        return ResponseEntity.ok(Map.of("count", count));
    }

    private RevisionInfraResult toRevisionResponse(RevisionAppDto result) {
        return new RevisionInfraResult(result.getRevNo(), result.getTitle(), result.getSummary(), result.getBody(),
                result.getChangeNote(), result.getUpdatedBy(), result.getCreatedAt());
    }

    private ShareInfraResult toShareResponse(ShareAppDto result) {
        return new ShareInfraResult(result.getToken(), result.getContentId(), result.getExpiresAt(),
                result.getShareUrl());
    }

}
