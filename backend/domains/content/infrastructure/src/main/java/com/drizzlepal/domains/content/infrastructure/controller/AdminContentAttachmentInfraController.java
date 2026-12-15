package com.drizzlepal.domains.content.infrastructure.controller;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.content.application.dto.AttachmentAppDto;
import com.drizzlepal.domains.content.application.exception.CurrentUserNotFoundAppException;
import com.drizzlepal.domains.content.application.port.ContentAuthorizationAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.infrastructure.controller.response.AttachmentInfraResult;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 管理端内容附件 HTTP 控制器：独立于个人内容控制器，路径为 /api/admin/contents/attachments，供前端浏览器直接通过
 * 9005 访问（不走网关）。
 */
@Tag(name = "管理端内容附件")
@RequestMapping("/api/admin/contents")
@RestController
public class AdminContentAttachmentInfraController implements InfrastructureController {

    /** 内容应用服务。 */
    private final ContentAppService contentService;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /** 构造管理端内容附件 HTTP 控制器：独立于个人内容控制器，路径为 /api/admin/contents/attachments，供前端浏览器直接通过9005 访问（不走网关）。 */
    public AdminContentAttachmentInfraController(ContentAppService contentService,
            TokenContextProvider tokenContextProvider) {
        this.contentService = contentService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 管理端：分页列出所有附件（含归档态），支持关键字（文件名/内容标题）、类型与归档筛选、排序。
     *
     * @param page     页码（从 1 开始）
     * @param size     每页大小
     * @param keyword  关键字（匹配文件名或关联内容标题，大小写不敏感；可为空）
     * @param kind     附件类型（如 IMAGE/VIDEO/DOC，可为空）
     * @param archived 是否归档（可为空）
     * @param sortBy   排序字段（sizeBytes/createdAt，可为空则按 created_at 降序）
     * @param asc      是否升序
     * @return 附件分页结果
     */
    @Operation(summary = "管理端：分页列出所有附件")
    @TraceLog
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    @GetMapping("/attachments")
    public ResponseEntity<PageResult<AttachmentInfraResult>> listAttachments(
            @Parameter(description = "页码（从 1 开始）") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "关键字（匹配文件名或关联内容标题）") @RequestParam(required = false) String keyword,
            @Parameter(description = "附件类型（如 IMAGE/VIDEO/DOC）") @RequestParam(required = false) String kind,
            @Parameter(description = "是否归档") @RequestParam(required = false) Boolean archived,
            @Parameter(description = "排序字段（sizeBytes/createdAt）") @RequestParam(required = false) String sortBy,
            @Parameter(description = "是否升序") @RequestParam(defaultValue = "false") boolean asc) {

        String ownerId = tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
        PageResult<AttachmentAppDto> resultPage = contentService.listAttachments(page, size, keyword, kind, archived,
                sortBy, asc, ownerId);
        PageResult<AttachmentInfraResult> responsePage = new PageResult<AttachmentInfraResult>(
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
    @RequirePermission(ContentAuthorizationAppPort.RESOURCE_ATTACHMENT)
    @PostMapping("/attachments/purge")
    public ResponseEntity<Map<String, Integer>> purgeArchivedAttachments() {

        int count = contentService.purgeArchivedAttachments();
        return ResponseEntity.ok(Map.of("count", count));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundAppException::new);
    }
}
