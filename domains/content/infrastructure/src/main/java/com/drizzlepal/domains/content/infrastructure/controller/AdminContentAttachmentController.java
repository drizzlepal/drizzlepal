package com.drizzlepal.domains.content.infrastructure.controller;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.domains.auth.api.AuthConstants;
import com.drizzlepal.domains.content.application.ContentService;
import com.drizzlepal.domains.content.application.exception.CurrentUserNotFoundException;
import com.drizzlepal.domains.content.application.result.AttachmentResult;
import com.drizzlepal.domains.content.infrastructure.controller.dto.AttachmentResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** 管理端内容附件 HTTP 控制器：独立于个人内容控制器，路径为 /api/admin/contents/attachments，** */
/** 供前端浏览器直接通过 9005 访问（不走网关）。 */
@Tag(name = "管理端内容附件")
@RequestMapping("/api/admin/contents")
@RestController
public class AdminContentAttachmentController {

    private final ContentService contentService;

    private final TokenContextProvider tokenContextProvider;

    public AdminContentAttachmentController(ContentService contentService, TokenContextProvider tokenContextProvider) {
        this.contentService = contentService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 管理端：列出所有附件（含归档态），附带归档时间与彻底删除时限。
     *
     * @return 附件列表
     */
    @Operation(summary = "管理端：列出所有附件")
    @GetMapping("/attachments")
    public ResponseEntity<List<AttachmentResponse>> listAllAttachments() {
        LogUtils.interfaceLog("接口调用 GET /api/admin/contents/attachments");
        return ResponseEntity.ok(contentService.listAttachments(tokenContextProvider.getUserId()
                .orElseThrow(CurrentUserNotFoundException::new)).stream()
                .map(r -> new AttachmentResponse(r.getId(), r.getContentId(), r.getFileName(), r.getMimeType(),
                        r.getSizeBytes(), r.getKind(), r.getUrl(), r.getArchived(), r.getArchivedAt(),
                        r.getPurgeAt(), r.getCreatedAt()))
                .toList());
    }

    /**
     * 管理端：物理删除已超彻底删除时限的归档附件（后台定时任务调用）。
     *
     * @return 本次清理的附件数量
     */
    @Operation(summary = "管理端：清理到期归档附件")
    @AuditLog(module = "content", action = "purgeArchivedAttachments", targetType = "content")
    @PostMapping("/attachments/purge")
    public ResponseEntity<Map<String, Integer>> purgeArchivedAttachments() {
        LogUtils.interfaceLog("接口调用 POST /api/admin/contents/attachments/purge");
        int count = contentService.purgeArchivedAttachments();
        return ResponseEntity.ok(Map.of("count", count));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundException::new);
    }
}
